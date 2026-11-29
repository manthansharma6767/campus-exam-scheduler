package com.manthan.campusexamscheduler.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsResponse {

    private long departmentCount;

    private long subjectCount;

    private long studentCount;

    private long examCount;

    private long upcomingExamCount;

    private long examsToday;

    private long seatingPlanCount;

    private long seatAssignmentCount;

    private long studentsMissingDateOfBirth;

    private long upcomingExamsMissingVenue;

    private LocalDate nextExamDate;
}
