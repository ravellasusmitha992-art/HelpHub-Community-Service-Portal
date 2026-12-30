import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestRejectedReasonsProxy",
  title: "Rejected request categories",
  description: "Review categories of rejected requests. Rejection reasons are not inferred.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Category",
  group: row => label(row.category),
  include: row => status(row.status) === 'REJECTED',
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "rejected",
      "Rejected",
      row => status(row.status) === 'REJECTED'
    ),
  ]
});
