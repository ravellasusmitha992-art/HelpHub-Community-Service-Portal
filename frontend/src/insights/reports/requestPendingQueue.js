import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestPendingQueue",
  title: "Pending review by category",
  description: "Identify categories with requests still awaiting initial approval.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Category",
  group: row => label(row.category),
  include: row => status(row.status) === 'PENDING',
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
