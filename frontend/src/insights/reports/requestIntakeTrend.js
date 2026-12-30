import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestIntakeTrend",
  title: "Request intake by month",
  description: "Compare request creation cohorts; status reflects the current snapshot.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Creation month",
  group: row => monthKey(row.createdAt),
  include: null,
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
      "pending",
      "Pending review",
      row => status(row.status) === 'PENDING'
    ),
    count(
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "rejected",
      "Rejected",
      row => status(row.status) === 'REJECTED'
    ),
  ]
});
