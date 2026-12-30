import requestLifecycle from "./reports/requestLifecycle.js";
import requestCategory from "./reports/requestCategory.js";
import requestLocation from "./reports/requestLocation.js";
import requestPriority from "./reports/requestPriority.js";
import requestOpenAging from "./reports/requestOpenAging.js";
import requestPendingQueue from "./reports/requestPendingQueue.js";
import requestApprovalQueue from "./reports/requestApprovalQueue.js";
import requestIntakeTrend from "./reports/requestIntakeTrend.js";
import requestOrganization from "./reports/requestOrganization.js";
import requestVolunteerCoverage from "./reports/requestVolunteerCoverage.js";
import requestCompletedCategories from "./reports/requestCompletedCategories.js";
import requestHighPriorityLocations from "./reports/requestHighPriorityLocations.js";
import requestRejectedReasonsProxy from "./reports/requestRejectedReasonsProxy.js";
import donationLifecycle from "./reports/donationLifecycle.js";
import donationCategories from "./reports/donationCategories.js";
import donationMonthly from "./reports/donationMonthly.js";
import donationOwnership from "./reports/donationOwnership.js";
import donationPrivacy from "./reports/donationPrivacy.js";
import donationCampaignChannel from "./reports/donationCampaignChannel.js";
import donationPendingTypes from "./reports/donationPendingTypes.js";
import donationApprovedTypes from "./reports/donationApprovedTypes.js";
import donationReceivedTypes from "./reports/donationReceivedTypes.js";
import donationMoneyBands from "./reports/donationMoneyBands.js";
import donationMoneyStatus from "./reports/donationMoneyStatus.js";
import donationMoneyTrend from "./reports/donationMoneyTrend.js";
import donationUnclaimedTypes from "./reports/donationUnclaimedTypes.js";
import taskStatus from "./reports/taskStatus.js";
import taskLocation from "./reports/taskLocation.js";
import taskOpenLocations from "./reports/taskOpenLocations.js";
import taskAvailabilityLocations from "./reports/taskAvailabilityLocations.js";
import taskAssignmentAge from "./reports/taskAssignmentAge.js";
import taskAssignmentTrend from "./reports/taskAssignmentTrend.js";
import taskCompletionTrend from "./reports/taskCompletionTrend.js";
import taskServiceByLocation from "./reports/taskServiceByLocation.js";
import taskDurationBands from "./reports/taskDurationBands.js";
import taskTrackingCoverage from "./reports/taskTrackingCoverage.js";
import taskRequestLink from "./reports/taskRequestLink.js";
import taskOrganization from "./reports/taskOrganization.js";
import taskStartDelay from "./reports/taskStartDelay.js";
import campaignStatus from "./reports/campaignStatus.js";
import campaignLocation from "./reports/campaignLocation.js";
import campaignWindow from "./reports/campaignWindow.js";
import campaignStart from "./reports/campaignStart.js";
import campaignEnd from "./reports/campaignEnd.js";
import campaignPastEnd from "./reports/campaignPastEnd.js";
import campaignFuture from "./reports/campaignFuture.js";
import recurringStatus from "./reports/recurringStatus.js";
import recurringFrequency from "./reports/recurringFrequency.js";
import recurringType from "./reports/recurringType.js";
import recurringCalendar from "./reports/recurringCalendar.js";
import recurringDue from "./reports/recurringDue.js";
import recurringPrivacy from "./reports/recurringPrivacy.js";
import pickupStatus from "./reports/pickupStatus.js";
import pickupDue from "./reports/pickupDue.js";
import pickupCalendar from "./reports/pickupCalendar.js";
import pickupTime from "./reports/pickupTime.js";
import pickupIntake from "./reports/pickupIntake.js";
import pickupCollectedTime from "./reports/pickupCollectedTime.js";
import notificationRead from "./reports/notificationRead.js";
import notificationMonth from "./reports/notificationMonth.js";
import notificationUnreadAge from "./reports/notificationUnreadAge.js";
import notificationReadAge from "./reports/notificationReadAge.js";
import volunteerAvailability from "./reports/volunteerAvailability.js";
import volunteerWorkload from "./reports/volunteerWorkload.js";

export const reports = [
  requestLifecycle,
  requestCategory,
  requestLocation,
  requestPriority,
  requestOpenAging,
  requestPendingQueue,
  requestApprovalQueue,
  requestIntakeTrend,
  requestOrganization,
  requestVolunteerCoverage,
  requestCompletedCategories,
  requestHighPriorityLocations,
  requestRejectedReasonsProxy,
  donationLifecycle,
  donationCategories,
  donationMonthly,
  donationOwnership,
  donationPrivacy,
  donationCampaignChannel,
  donationPendingTypes,
  donationApprovedTypes,
  donationReceivedTypes,
  donationMoneyBands,
  donationMoneyStatus,
  donationMoneyTrend,
  donationUnclaimedTypes,
  taskStatus,
  taskLocation,
  taskOpenLocations,
  taskAvailabilityLocations,
  taskAssignmentAge,
  taskAssignmentTrend,
  taskCompletionTrend,
  taskServiceByLocation,
  taskDurationBands,
  taskTrackingCoverage,
  taskRequestLink,
  taskOrganization,
  taskStartDelay,
  campaignStatus,
  campaignLocation,
  campaignWindow,
  campaignStart,
  campaignEnd,
  campaignPastEnd,
  campaignFuture,
  recurringStatus,
  recurringFrequency,
  recurringType,
  recurringCalendar,
  recurringDue,
  recurringPrivacy,
  pickupStatus,
  pickupDue,
  pickupCalendar,
  pickupTime,
  pickupIntake,
  pickupCollectedTime,
  notificationRead,
  notificationMonth,
  notificationUnreadAge,
  notificationReadAge,
  volunteerAvailability,
  volunteerWorkload,
];

export function reportsForRole(role) {
  return reports.filter(report => report.roles.includes(role));
}
