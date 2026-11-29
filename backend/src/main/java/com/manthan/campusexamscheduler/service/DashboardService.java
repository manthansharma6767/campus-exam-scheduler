package com.manthan.campusexamscheduler.service;

import com.manthan.campusexamscheduler.dto.DashboardStatsResponse;
import com.manthan.campusexamscheduler.repository.DepartmentRepository;
import com.manthan.campusexamscheduler.repository.ExamRepository;
import com.manthan.campusexamscheduler.repository.SeatAssignmentRepository;
import com.manthan.campusexamscheduler.repository.SeatingPlanRepository;
import com.manthan.campusexamscheduler.repository.StudentRepository;
import com.manthan.campusexamscheduler.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final String UNASSIGNED_VENUE = "Not assigned";

    private final DepartmentRepository departmentRepository;
    private final SubjectRepository subjectRepository;
    private final StudentRepository studentRepository;
    private final ExamRepository examRepository;
    private final SeatingPlanRepository seatingPlanRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;

    @Transactional(readOnly = true)
    public DashboardStatsResponse getStats() {
        LocalDate today = LocalDate.now();
        return DashboardStatsResponse.builder()
                .departmentCount(departmentRepository.count())
                .subjectCount(subjectRepository.count())
                .studentCount(studentRepository.count())
                .examCount(examRepository.count())
                .upcomingExamCount(examRepository.countByExamDateGreaterThanEqual(today))
                .examsToday(examRepository.countByExamDate(today))
                .seatingPlanCount(seatingPlanRepository.count())
                .seatAssignmentCount(seatAssignmentRepository.count())
                .studentsMissingDateOfBirth(studentRepository.countByDateOfBirthIsNull())
                .upcomingExamsMissingVenue(examRepository.countUpcomingExamsMissingVenue(
                        today, UNASSIGNED_VENUE))
                .nextExamDate(examRepository.findNextExamDate(today))
                .build();
    }
}
