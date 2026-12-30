import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestVolunteerCoverage",
  title: "Request volunteer coverage",
  description: "Review whether open cases have a volunteer assignment.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Volunteer assignment",
  group: row => email(row.assignedVolunteerEmail) ? 'Volunteer assigned' : 'No volunteer assigned',
  include: isRequestOpen,
  metrics: [
    count(
      "records",
      "Requests"
    ),
    count(
      "open",
      "Open requests",
      isRequestOpen
    ),
    count(
      "high",
      "High priority",
      row => status(row.priority) === 'HIGH'
    ),
    count(
      "assigned",
      "With volunteer",
      row => Boolean(email(row.assignedVolunteerEmail))
    ),
    count(
      "old",
      "Open 7+ days",
      (row, filters) => isRequestOpen(row) && daysBetween(row.createdAt, filters.asOf) >= 7
    ),
  ]
});
