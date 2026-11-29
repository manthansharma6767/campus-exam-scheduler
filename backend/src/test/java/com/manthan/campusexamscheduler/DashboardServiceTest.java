package com.manthan.campusexamscheduler;

import com.manthan.campusexamscheduler.repository.DepartmentRepository;
import com.manthan.campusexamscheduler.repository.ExamRepository;
import com.manthan.campusexamscheduler.repository.SeatAssignmentRepository;
import com.manthan.campusexamscheduler.repository.SeatingPlanRepository;
import com.manthan.campusexamscheduler.repository.StudentRepository;
import com.manthan.campusexamscheduler.repository.SubjectRepository;
import com.manthan.campusexamscheduler.service.DashboardService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    @Test
    void mapsRepositoryCountsAndNextExamDate() {
        DepartmentRepository departments = mock(DepartmentRepository.class);
        SubjectRepository subjects = mock(SubjectRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        ExamRepository exams = mock(ExamRepository.class);
        SeatingPlanRepository seatingPlans = mock(SeatingPlanRepository.class);
        SeatAssignmentRepository seatAssignments = mock(SeatAssignmentRepository.class);

        LocalDate nextExamDate = LocalDate.of(2026, 12, 14);
        when(departments.count()).thenReturn(3L);
        when(subjects.count()).thenReturn(12L);
        when(students.count()).thenReturn(250L);
        when(exams.count()).thenReturn(18L);
        when(exams.countByExamDateGreaterThanEqual(any(LocalDate.class))).thenReturn(7L);
        when(exams.countByExamDate(any(LocalDate.class))).thenReturn(2L);
        when(seatingPlans.count()).thenReturn(4L);
        when(seatAssignments.count()).thenReturn(300L);
        when(students.countByDateOfBirthIsNull()).thenReturn(5L);
        when(exams.countUpcomingExamsMissingVenue(any(LocalDate.class), eq("Not assigned")))
                .thenReturn(6L);
        when(exams.findNextExamDate(any(LocalDate.class))).thenReturn(nextExamDate);

        var stats = new DashboardService(
                departments,
                subjects,
                students,
                exams,
                seatingPlans,
                seatAssignments
        ).getStats();

        assertEquals(3, stats.getDepartmentCount());
        assertEquals(12, stats.getSubjectCount());
        assertEquals(250, stats.getStudentCount());
        assertEquals(18, stats.getExamCount());
        assertEquals(7, stats.getUpcomingExamCount());
        assertEquals(2, stats.getExamsToday());
        assertEquals(4, stats.getSeatingPlanCount());
        assertEquals(300, stats.getSeatAssignmentCount());
        assertEquals(5, stats.getStudentsMissingDateOfBirth());
        assertEquals(6, stats.getUpcomingExamsMissingVenue());
        assertEquals(nextExamDate, stats.getNextExamDate());
        verify(exams).countUpcomingExamsMissingVenue(any(LocalDate.class), eq("Not assigned"));
    }
}
