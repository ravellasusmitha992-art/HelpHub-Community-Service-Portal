import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskServiceByLocation",
  title: "Tracked service hours by location",
  description: "Calculate time only from valid completed task start/end timestamps.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "completedAt",
  groupTitle: "Location",
  group: row => label(row.location),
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
    average(
      "meanHours",
      "Mean tracked service hours",
      taskHours
    ),
    median(
      "medianHours",
      "Median tracked service hours",
      taskHours
    ),
  ]
});
