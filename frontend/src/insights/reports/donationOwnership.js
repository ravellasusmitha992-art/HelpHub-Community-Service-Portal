import { count, sum, average, percent, unique, median, validateReport } from "../engine.js";
import { label, status, email, validId, monthKey, ageBand, daysBetween, nonnegative, isRequestOpen, isDonationOpen, isTaskOpen, isTaskAssigned, isReceived, moneyCents, taskHours, elapsedHours, durationBand, campaignWindow, scheduleBand, text } from "../values.js";

export default validateReport({
  id: "donationOwnership",
  title: "Donation organization ownership",
  description: "Track visible donations still awaiting organization ownership.",
  source: "donations",
  roles: [
    "DONOR",
    "NGO",
    "ADMIN",
  ],
  dateField: "createdAt",
  groupTitle: "Organization assignment",
  group: row => email(row.ngoEmail) ? 'Organization assigned' : 'Unclaimed',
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
    count(
      "unclaimed",
      "Unclaimed donations",
      row => !email(row.ngoEmail)
    ),
  ]
});
