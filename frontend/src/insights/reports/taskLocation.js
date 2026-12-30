import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskLocation",
  title: "Volunteer work by location",
  description: "Compare locations for task availability and ongoing work.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Location",
  group: row => label(row.location),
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
