import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskAvailabilityLocations",
  title: "Available opportunities",
  description: "Find the locations of unassigned available opportunities.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "assignedAt",
  groupTitle: "Location",
  group: row => label(row.location),
  include: row => status(row.status) === 'AVAILABLE',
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
      "linked",
      "Linked to help request",
      row => Boolean(validId(row.helpRequestId))
    ),
  ]
});
