import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestCompletedCategories",
  title: "Completed request categories",
  description: "Analyze needs represented by completed records; dates describe intake, not completion.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Category",
  group: row => label(row.category),
  include: row => status(row.status) === 'COMPLETED',
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "assigned",
      "With volunteer",
      row => Boolean(email(row.assignedVolunteerEmail))
    ),
  ]
});
