package com.workerscommittee.committee_backend.service;

import com.workerscommittee.committee_backend.dto.AttendanceDto;
import com.workerscommittee.committee_backend.dto.AttendanceSessionDto;
import com.workerscommittee.committee_backend.dto.CheckInRequestDto;

public interface AttendanceService {
    AttendanceSessionDto getCurrentSession();
    AttendanceSessionDto openSession(String employeeId);
    void closeSession(String employeeId);
    AttendanceDto checkIn(CheckInRequestDto request, String employeeId);
    AttendanceDto hostCheckIn(String employeeId);
    void removeAttendance(Long attendanceId, String employeeId);
}