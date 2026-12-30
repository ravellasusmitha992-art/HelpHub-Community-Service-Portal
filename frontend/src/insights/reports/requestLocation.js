import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "requestLocation",
  title: "Request location demand",
  description: "Identify locations with outstanding community service requests.",
  source: "requests",
  roles: [
    "USER",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Location",
  group: row => label(row.location),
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
