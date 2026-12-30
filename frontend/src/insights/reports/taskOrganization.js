import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskOrganization",
  title: "Organization assignment coverage",
  description: "Compare organization-owned assignments and other visible tasks.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Organization assignment",
  group: row => email(row.assignedNgoEmail) ? 'Organization assigned' : 'Unassigned organization',
  include: null,
  metrics: [
    count(
      "records",
      "Tasks"
    ),
    count(
      "available",
      "Available",
      row => status(row.status) === 'AVAILABLE'
    ),
    count(
      "active",
      "Assigned or in progress",
      isTaskAssigned
    ),
    count(
      "complete",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "linked",
      "Linked to help request",
      row => Boolean(validId(row.helpRequestId))
    ),
  ]
});
