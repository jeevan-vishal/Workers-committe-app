package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.AttendanceDto;
import com.workerscommittee.committee_backend.dto.AttendanceSessionDto;
import com.workerscommittee.committee_backend.dto.CheckInRequestDto;
import com.workerscommittee.committee_backend.entity.Attendance;
import com.workerscommittee.committee_backend.entity.AttendanceSession;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.repository.AttendanceRepository;
import com.workerscommittee.committee_backend.repository.AttendanceSessionRepository;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private static final long ROTATION_SECONDS = 30L;
    private static final String TOKEN_PREFIX = "WCA";
    private static final double EARTH_RADIUS_METERS = 6_371_000;

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRepository attendanceRepository;
    private final MemberRepository memberRepository;

    @Value("${attendance.qr.secret:WorkersCommitteeAttendanceSecret}")
    private String qrSecret;

    @Value("${attendance.office.latitude:13.0827}")
    private double officeLatitude;

    @Value("${attendance.office.longitude:80.2707}")
    private double officeLongitude;

    @Value("${attendance.office.radius-meters:200}")
    private double officeRadiusMeters;

    @Override
    public AttendanceSessionDto getCurrentSession() {
        Optional<AttendanceSession> session = sessionRepository.findFirstByActiveTrueOrderByCreatedAtDesc();
        return session.map(this::mapSession).orElse(new AttendanceSessionDto());
    }

    @Override
    public AttendanceSessionDto openSession(String employeeId) {
        Member admin = requireAdmin(employeeId);

        List<AttendanceSession> openSessions = sessionRepository.findByActiveTrue();
        openSessions.forEach(s -> {
            s.setActive(false);
            s.setClosedAt(LocalDateTime.now());
        });
        sessionRepository.saveAll(openSessions);

        AttendanceSession session = AttendanceSession.builder()
                .active(true)
                .startedAt(LocalDateTime.now())
                .startedBy(admin)
                .build();
        return mapSession(sessionRepository.save(session));
    }

    @Override
    public void closeSession(String employeeId) {
        requireAdmin(employeeId);

        AttendanceSession session = sessionRepository.findFirstByActiveTrueOrderByCreatedAtDesc()
                .orElseThrow(() -> new RuntimeException("No active attendance session"));
        session.setActive(false);
        session.setClosedAt(LocalDateTime.now());
        sessionRepository.save(session);
    }

    @Override
    public AttendanceDto checkIn(CheckInRequestDto request, String employeeId) {
        if (request.getQrToken() == null || request.getQrToken().isBlank()) {
            throw new RuntimeException("Invalid or expired QR code");
        }
        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new RuntimeException("Location is required to check in. Please enable location access.");
        }
        String method = request.getMethod();
        if (method == null || method.isBlank()) {
            method = "SELF_SCAN";
        }
        if (!"SELF_SCAN".equals(method)) {
            throw new RuntimeException("Invalid check-in method");
        }

        AttendanceSession session = validateToken(request.getQrToken());

        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));

        double distance = 0;
        if (officeRadiusMeters > 0) {
            distance = distanceMeters(request.getLatitude(), request.getLongitude(),
                    officeLatitude, officeLongitude);
            if (distance > officeRadiusMeters) {
                throw new RuntimeException("You are outside the office area. Please move closer to the office to check in.");
            }
        }

        if (attendanceRepository.findBySessionIdAndMemberId(session.getId(), member.getId()).isPresent()) {
            throw new RuntimeException("You have already checked in for this session");
        }

        Attendance attendance = Attendance.builder()
                .session(session)
                .member(member)
                .qrToken(request.getQrToken())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .distanceMeters(Math.round(distance * 100.0) / 100.0)
                .checkInMethod("SELF_SCAN")
                .checkedInAt(LocalDateTime.now())
                .build();
        return mapAttendance(attendanceRepository.save(attendance));
    }

    @Override
    public AttendanceDto hostCheckIn(String employeeId) {
        Member admin = requireAdmin(employeeId);

        AttendanceSession session = sessionRepository.findFirstByActiveTrueOrderByCreatedAtDesc()
                .orElseThrow(() -> new RuntimeException("No active attendance session"));

        if (session.getStartedBy() == null || !session.getStartedBy().getId().equals(admin.getId())) {
            throw new RuntimeException("Only the host who generated the QR code can mark attendance");
        }

        if (attendanceRepository.findBySessionIdAndMemberId(session.getId(), admin.getId()).isPresent()) {
            throw new RuntimeException("You have already checked in for this session");
        }

        Attendance attendance = Attendance.builder()
                .session(session)
                .member(admin)
                .checkInMethod("HOST_AUTO")
                .checkedInAt(LocalDateTime.now())
                .build();
        return mapAttendance(attendanceRepository.save(attendance));
    }

    @Override
    public void removeAttendance(Long attendanceId, String employeeId) {
        requireAdmin(employeeId);

        Attendance attendance = attendanceRepository.findById(attendanceId)
                .orElseThrow(() -> new RuntimeException("Attendance record not found"));
        attendanceRepository.delete(attendance);
    }

    private AttendanceSession validateToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 4 || !parts[0].equals(TOKEN_PREFIX)) {
            throw new RuntimeException("Invalid or expired QR code");
        }

        Long sessionId;
        long bucket;
        try {
            sessionId = Long.parseLong(parts[1]);
            bucket = Long.parseLong(parts[2]);
        } catch (NumberFormatException e) {
            throw new RuntimeException("Invalid or expired QR code");
        }

        boolean sigMatches = MessageDigest.isEqual(
                sign(sessionId, bucket).getBytes(StandardCharsets.UTF_8),
                parts[3].getBytes(StandardCharsets.UTF_8));
        if (!sigMatches) {
            throw new RuntimeException("Invalid or expired QR code");
        }

        long currentBucket = System.currentTimeMillis() / 1000 / ROTATION_SECONDS;
        if (bucket > currentBucket || bucket < currentBucket - 1) {
            throw new RuntimeException("QR code has expired. Ask the admin to refresh the QR code.");
        }

        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Invalid QR code"));
        if (!session.isActive()) {
            throw new RuntimeException("Attendance has been closed");
        }
        return session;
    }

    private String generateToken(Long sessionId) {
        long bucket = System.currentTimeMillis() / 1000 / ROTATION_SECONDS;
        String signature = sign(sessionId, bucket);
        return TOKEN_PREFIX + "." + sessionId + "." + bucket + "." + signature;
    }

    private String sign(Long sessionId, long bucket) {
        String data = sessionId + ":" + bucket;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(qrSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return new String(Hex.encode(raw));
        } catch (NoSuchAlgorithmException | java.security.InvalidKeyException e) {
            throw new RuntimeException("Could not sign QR code");
        }
    }

    private double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    private Member requireAdmin(String employeeId) {
        Member member = memberRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Member not found"));
        String role = member.getRole().name();
        if (!"ADMIN".equals(role) && !"SUPER_ADMIN".equals(role)) {
            throw new RuntimeException("Only admins can perform this action");
        }
        return member;
    }

    private AttendanceSessionDto mapSession(AttendanceSession session) {
        AttendanceSessionDto dto = new AttendanceSessionDto();
        dto.setSessionId(session.getId());
        dto.setActive(session.isActive());
        dto.setStartedAt(session.getStartedAt());
        dto.setClosedAt(session.getClosedAt());
        dto.setToken(generateToken(session.getId()));
        dto.setExpiresInSeconds((int) (ROTATION_SECONDS - (System.currentTimeMillis() / 1000) % ROTATION_SECONDS));
        if (session.getStartedBy() != null) {
            dto.setHostEmployeeId(session.getStartedBy().getEmployeeId());
            dto.setHostName(session.getStartedBy().getFullName());
        }

        List<Attendance> attendees = attendanceRepository.findBySessionIdOrderByCheckedInAtAsc(session.getId());
        dto.setAttendees(attendees.stream().map(this::mapAttendance).collect(Collectors.toList()));
        dto.setAttendeeCount(attendees.size());
        return dto;
    }

    private AttendanceDto mapAttendance(Attendance attendance) {
        AttendanceDto dto = new AttendanceDto();
        dto.setId(attendance.getId());
        dto.setMemberId(attendance.getMember().getId());
        dto.setEmployeeId(attendance.getMember().getEmployeeId());
        dto.setMemberName(attendance.getMember().getFullName());
        dto.setDepartment(attendance.getMember().getDepartment());
        dto.setCheckedInAt(attendance.getCheckedInAt());
        dto.setLatitude(attendance.getLatitude());
        dto.setLongitude(attendance.getLongitude());
        dto.setCheckInMethod(attendance.getCheckInMethod());
        return dto;
    }
}