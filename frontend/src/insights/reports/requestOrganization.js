import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestOrganization",
  title: "Organization ownership",
  description: "Separate requests claimed by an organization from those still unclaimed.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Organization assignment",
  group: row => email(row.managedByNgoEmail) ? 'Organization assigned' : 'Unclaimed',
  include: null,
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
      "completed",
      "Completed",
      row => status(row.status) === 'COMPLETED'
    ),
    count(
      "high",
      "High priority",
      row => status(row.priority) === 'HIGH'
    ),
    count(
      "unmanaged",
      "Unclaimed open requests",
      row => isRequestOpen(row) && !email(row.managedByNgoEmail)
    ),
  ]
});
