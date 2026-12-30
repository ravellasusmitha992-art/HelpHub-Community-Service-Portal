import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "volunteerWorkload",
  title: "Volunteer assignment workload",
  description: "Review count of assignment titles returned for the organization, not total platform assignments.",
  source: "volunteers",
  roles: [
    "NGO",
  ],
  dateField: "",
  groupTitle: "Listed organization assignments",
  group: row => !Array.isArray(row.assignedTasks) ? 'Unavailable' : row.assignedTasks.length === 0 ? 'None' : row.assignedTasks.length === 1 ? 'One' : 'Two or more',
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
    average(
      "avgAssignments",
      "Mean listed assignments",
      row => Array.isArray(row.assignedTasks) ? row.assignedTasks.length : null
    ),
  ]
});
