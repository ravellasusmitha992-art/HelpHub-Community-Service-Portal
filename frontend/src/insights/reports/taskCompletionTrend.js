import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "taskCompletionTrend",
  title: "Task completion trend",
  description: "Summarize completed work by completion month.",
  source: "tasks",
  roles: [
    "VOLUNTEER",
    "NGO",
    "ADMIN",
  ],
  dateField: "completedAt",
  groupTitle: "Completion month",
  group: row => monthKey(row.completedAt),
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
