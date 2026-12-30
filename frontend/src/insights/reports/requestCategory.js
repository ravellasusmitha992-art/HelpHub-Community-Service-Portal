import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestCategory",
  title: "Community need categories",
  description: "See which categories account for demand and high-priority cases.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Category",
  group: row => label(row.category),
  include: null,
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
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "high",
      "High priority",
      row => status(row.priority) === 'HIGH'
    ),
  ]
});
