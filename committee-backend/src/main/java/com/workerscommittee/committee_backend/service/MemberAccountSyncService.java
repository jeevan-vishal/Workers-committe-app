package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.entity.CommitteeRole;
import com.workerscommittee.committee_backend.entity.Member;
import com.workerscommittee.committee_backend.entity.Role;
import com.workerscommittee.committee_backend.repository.MemberRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class MemberAccountSyncService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberAccountSyncService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Member syncFromSupabase(Map<String, Object> row, String authEmail) {
        String employeeId = text(row.get("employee_id"));
        if (employeeId == null || employeeId.isBlank()) {
            throw new IllegalArgumentException("Member profile is missing employee_id");
        }
        String email = firstNonBlank(text(row.get("email")), authEmail);

        Member member = memberRepository.findByEmployeeId(employeeId).orElse(null);
        if (member == null && email != null) {
            member = memberRepository.findByEmailIgnoreCase(email).orElse(null);
        }

        boolean isNew = member == null;
        if (isNew) {
            member = Member.builder()
                    .employeeId(employeeId)
                    .fullName(resolveFullName(row, email, employeeId))
                    .department(resolveDepartment(row))
                    .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                    .role(resolveRole(row.get("role")))
                    .isActive(true)
                    .build();
        }

        member.setFullName(resolveFullName(row, email, employeeId));
        member.setDepartment(resolveDepartment(row));
        member.setRole(resolveRole(row.get("role")));

        Object activeObj = row.get("is_active");
        if (activeObj instanceof Boolean active) {
            member.setActive(active);
        }

        String committeeRole = text(row.get("committee_role"));
        if (committeeRole != null && !committeeRole.isBlank()) {
            try {
                member.setCommitteeRole(CommitteeRole.valueOf(committeeRole.trim().toUpperCase()));
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (email != null) {
            Long memberId = member.getId();
            boolean emailTakenByOther = memberRepository.findByEmailIgnoreCase(email)
                    .map(other -> memberId == null || !other.getId().equals(memberId))
                    .orElse(false);
            if (!emailTakenByOther) {
                member.setEmail(email);
            }
        }

        return memberRepository.save(member);
    }

    private Role resolveRole(Object raw) {
        String value = raw == null ? "" : raw.toString();
        if ("ADMIN".equalsIgnoreCase(value) || "SUPER_ADMIN".equalsIgnoreCase(value)) {
            return Role.ADMIN;
        }
        return Role.MEMBER;
    }

    private String resolveFullName(Map<String, Object> row, String email, String employeeId) {
        String fullName = firstNonBlank(text(row.get("full_name")), text(row.get("name")));
        if (fullName != null) {
            return fullName;
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return employeeId;
    }

    private String resolveDepartment(Map<String, Object> row) {
        String department = text(row.get("department"));
        return department == null || department.isBlank() ? "General" : department;
    }

    private static String text(Object value) {
        return value == null ? null : value.toString().trim();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
