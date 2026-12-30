import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestHighPriorityLocations",
  title: "High priority locations",
  description: "Locate open high-priority cases for human triage.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Location",
  group: row => label(row.location),
  include: row => isRequestOpen(row) && status(row.priority) === 'HIGH',
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "pending",
      "Pending review",
      row => status(row.status) === 'PENDING'
    ),
    count(
      "approved",
      "Approved",
      row => status(row.status) === 'APPROVED'
    ),
    count(
      "old",
      "Open 7+ days",
      (row, filters) => isRequestOpen(row) && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
    count(
      "unmanaged",
      "Unclaimed open requests",
      row => isRequestOpen(row) && !email(row.managedByNgoEmail)
    ),
  ]
});
