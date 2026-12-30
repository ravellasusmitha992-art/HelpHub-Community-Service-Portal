import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationPrivacy",
  title: "Donation privacy preferences",
  description: "Summarize named and anonymous donations without displaying donor identities.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Privacy preference",
  group: row => row.anonymous === true ? 'Anonymous' : 'Named',
  include: null,
  metrics: [
    count(
      "records",
      "Donations"
    ),
    count(
      "anonymous",
      "Anonymous records",
      row => row.anonymous === true
    ),
    count(
      "received",
      "Received or completed",
      isReceived
    ),
    count(
      "money",
      "Monetary records",
      row => text(row.donationType).toLowerCase() === 'money'
    ),
  ]
});
