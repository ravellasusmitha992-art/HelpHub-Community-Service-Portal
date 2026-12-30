import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "volunteerAvailability",
  title: "Volunteer availability",
  description: "Review visible volunteer availability. Date and status filters are disabled for this report.",
  source: "volunteers",
  roles: [
    "NGO",
  ],
  dateField: "",
  groupTitle: "Availability",
  group: row => row.available === true ? 'Available' : row.available === false ? 'Busy' : 'Unknown',
  include: null,
  metrics: [
    count(
      "records",
      "Volunteers"
    ),
    count(
      "available",
      "Available",
      row => row.available === true
    ),
    count(
      "busy",
      "Busy",
      row => row.available === false
    ),
    sum(
      "assignments",
      "Listed organization assignments",
      row => Array.isArray(row.assignedTasks) ? row.assignedTasks.length : null
    ),
    percent(
      "availability",
      "Availability rate (%)",
      row => row.available === true
    ),
  ]
});
