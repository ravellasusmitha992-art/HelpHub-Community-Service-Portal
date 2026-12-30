import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskTrackingCoverage",
  title: "Service time data quality",
  description: "Identify completed work with missing or invalid timestamps.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "completedAt",
  groupTitle: "Time tracking",
  group: row => taskHours(row) === null ? 'No valid tracked hours' : 'Hours tracked',
  include: row => status(row.status) === 'COMPLETED',
  metrics: [
    count(
      "records",
      "Tasks"
    ),
    count(
      "tracked",
      "Completed with valid timestamps",
      row => taskHours(row) !== null
    ),
    sum(
      "hours",
      "Tracked service hours",
      taskHours
    ),
  ]
});
