import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestApprovalQueue",
  title: "Approved requests by location",
  description: "Check approved cases awaiting fulfillment.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Location",
  group: row => label(row.location),
  include: row => status(row.status) === 'APPROVED',
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "assigned",
      "With volunteer",
      row => Boolean(email(row.assignedVolunteerEmail))
    ),
    count(
      "high",
      "High priority",
      row => status(row.priority) === 'HIGH'
    ),
    count(
      "old",
      "Open 7+ days",
      (row, filters) => isRequestOpen(row) && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
  ]
});
