import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationCategories",
  title: "Donation type mix",
  description: "Compare item and monetary donation categories.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Donation type",
  group: row => label(row.donationType),
  include: null,
  metrics: [
    count(
      "records",
      "Donations"
    ),
    count(
      "open",
      "Pending or approved",
      isDonationOpen
    ),
    count(
      "received",
      "Received or completed",
      isReceived
    ),
    percent(
      "fulfillment",
      "Received rate (%)",
      isReceived
    ),
  ]
});
