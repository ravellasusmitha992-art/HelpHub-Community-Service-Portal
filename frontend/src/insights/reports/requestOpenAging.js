import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestOpenAging",
  title: "Open request aging",
  description: "Group active cases by age as of the selected reference date.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Request age",
  group: (row, filters) => ageBand(daysBetween(row.createdAt, filters.asOf)),
  include: isRequestOpen,
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "high",
      "High priority",
      row => status(row.priority) === 'HIGH'
    ),
    average(
      "avgAge",
      "Mean open age (days)",
      (row, filters) => isRequestOpen(row) ? nonnegative(daysBetween(row.createdAt, filters.asOf)) : null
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
