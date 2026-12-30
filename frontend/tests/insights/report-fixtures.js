// Synthetic fixture data shared across the report suites. No real personal records.
export const fixtures = {
  campaigns: {
    actor: {
      "role": "NGO",
      "email": "ngo@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "createdByNgoEmail": "ngo@example.invalid",
        "location": "North",
        "title": "Food drive",
        "status": "ACTIVE",
        "startDate": "2026-06-01",
        "endDate": "2026-06-20"
      },
      {
        "id": 2,
        "createdByNgoEmail": "ngo@example.invalid",
        "location": "South",
        "title": "Health drive",
        "status": "UPCOMING",
        "startDate": "2026-06-20",
        "endDate": "2026-06-30"
      },
      {
        "id": 3,
        "createdByNgoEmail": "ngo@example.invalid",
        "location": "North",
        "title": "School kits",
        "status": "COMPLETED",
        "startDate": "2026-05-01",
        "endDate": "2026-05-20"
      },
      {
        "id": 4,
        "createdByNgoEmail": "ngo@example.invalid",
        "location": "East",
        "title": "Blankets",
        "status": "ACTIVE",
        "startDate": "2026-05-01",
        "endDate": "2026-06-10"
      }
    ]
  },
  donations: {
    actor: {
      "role": "DONOR",
      "email": "donor@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "donorEmail": "donor@example.invalid",
        "donationType": "Money",
        "amount": 125.5,
        "status": "PENDING",
        "createdAt": "2026-06-01T09:00:00Z",
        "anonymous": false
      },
      {
        "id": 2,
        "donorEmail": "donor@example.invalid",
        "donationType": "Food",
        "status": "APPROVED",
        "createdAt": "2026-06-13T10:00:00Z",
        "ngoEmail": "ngo@example.invalid",
        "anonymous": true
      },
      {
        "id": 3,
        "donorEmail": "donor@example.invalid",
        "donationType": "Money",
        "amount": 250,
        "status": "RECEIVED",
        "createdAt": "2026-05-20T08:00:00Z",
        "campaignId": 7,
        "ngoEmail": "ngo@example.invalid",
        "anonymous": true
      },
      {
        "id": 4,
        "donorEmail": "donor@example.invalid",
        "donationType": "Clothes",
        "status": "COMPLETED",
        "createdAt": "2026-06-13T10:00:00Z",
        "ngoEmail": "ngo@example.invalid",
        "anonymous": false
      }
    ]
  },
  notifications: {
    actor: {
      "role": "NGO",
      "email": "ngo@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "recipientEmail": "ngo@example.invalid",
        "title": "Request added",
        "read": false,
        "createdAt": "2026-06-01T09:00:00Z"
      },
      {
        "id": 2,
        "recipientEmail": "ngo@example.invalid",
        "title": "Donation recorded",
        "read": false,
        "createdAt": "2026-06-13T10:00:00Z"
      },
      {
        "id": 3,
        "recipientEmail": "ngo@example.invalid",
        "title": "Request added",
        "read": true,
        "createdAt": "2026-05-20T08:00:00Z"
      },
      {
        "id": 4,
        "recipientEmail": "ngo@example.invalid",
        "title": "Task assigned",
        "read": true,
        "createdAt": "2026-06-13T10:00:00Z"
      }
    ]
  },
  pickups: {
    actor: {
      "role": "DONOR",
      "email": "donor@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "donorEmail": "donor@example.invalid",
        "donationId": 1,
        "status": "SCHEDULED",
        "preferredDate": "2026-06-15",
        "preferredTime": "10:00:00",
        "createdAt": "2026-06-01T09:00:00Z"
      },
      {
        "id": 2,
        "donorEmail": "donor@example.invalid",
        "donationId": 2,
        "status": "SCHEDULED",
        "preferredDate": "2026-06-20",
        "preferredTime": "14:00:00",
        "createdAt": "2026-06-13T10:00:00Z"
      },
      {
        "id": 3,
        "donorEmail": "donor@example.invalid",
        "donationId": 3,
        "status": "COLLECTED",
        "preferredDate": "2026-05-20",
        "preferredTime": "09:00:00",
        "createdAt": "2026-05-20T08:00:00Z"
      },
      {
        "id": 4,
        "donorEmail": "donor@example.invalid",
        "donationId": 4,
        "status": "CANCELLED",
        "preferredDate": "2026-06-10",
        "preferredTime": "18:00:00",
        "createdAt": "2026-06-13T10:00:00Z"
      }
    ]
  },
  recurring: {
    actor: {
      "role": "DONOR",
      "email": "donor@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "donorEmail": "donor@example.invalid",
        "donationType": "Food",
        "frequency": "WEEKLY",
        "status": "ACTIVE",
        "nextScheduledDate": "2026-06-15",
        "createdAt": "2026-06-01T09:00:00Z",
        "anonymous": false
      },
      {
        "id": 2,
        "donorEmail": "donor@example.invalid",
        "donationType": "Money",
        "frequency": "MONTHLY",
        "status": "PAUSED",
        "nextScheduledDate": "2026-06-20",
        "createdAt": "2026-06-13T10:00:00Z",
        "anonymous": true
      },
      {
        "id": 3,
        "donorEmail": "donor@example.invalid",
        "donationType": "Clothes",
        "frequency": "MONTHLY",
        "status": "CANCELLED",
        "nextScheduledDate": "2026-05-20",
        "createdAt": "2026-05-20T08:00:00Z",
        "anonymous": false
      },
      {
        "id": 4,
        "donorEmail": "donor@example.invalid",
        "donationType": "Money",
        "frequency": "WEEKLY",
        "status": "ACTIVE",
        "nextScheduledDate": "2026-06-10",
        "createdAt": "2026-06-13T10:00:00Z",
        "anonymous": true
      }
    ]
  },
  requests: {
    actor: {
      "role": "USER",
      "email": "member@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "requesterEmail": "member@example.invalid",
        "category": "Food",
        "location": "North",
        "status": "PENDING",
        "priority": "HIGH",
        "createdAt": "2026-06-01T09:00:00Z"
      },
      {
        "id": 2,
        "requesterEmail": "member@example.invalid",
        "category": "Medical",
        "location": "South",
        "status": "APPROVED",
        "priority": "MEDIUM",
        "createdAt": "2026-06-13T10:00:00Z",
        "managedByNgoEmail": "ngo@example.invalid",
        "assignedVolunteerEmail": "volunteer@example.invalid"
      },
      {
        "id": 3,
        "requesterEmail": "member@example.invalid",
        "category": "Food",
        "location": "North",
        "status": "COMPLETED",
        "priority": "LOW",
        "createdAt": "2026-05-20T08:00:00Z",
        "managedByNgoEmail": "ngo@example.invalid"
      },
      {
        "id": 4,
        "requesterEmail": "member@example.invalid",
        "category": "Education",
        "location": "East",
        "status": "REJECTED",
        "priority": "MEDIUM",
        "createdAt": "2026-06-13T10:00:00Z"
      }
    ]
  },
  tasks: {
    actor: {
      "role": "VOLUNTEER",
      "email": "volunteer@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "location": "North",
        "status": "AVAILABLE",
        "title": "Food collection"
      },
      {
        "id": 2,
        "location": "South",
        "status": "ASSIGNED",
        "volunteerEmail": "volunteer@example.invalid",
        "assignedNgoEmail": "ngo@example.invalid",
        "assignedAt": "2026-06-01T09:00:00Z",
        "title": "Pack supplies"
      },
      {
        "id": 3,
        "location": "North",
        "status": "COMPLETED",
        "volunteerEmail": "volunteer@example.invalid",
        "assignedNgoEmail": "ngo@example.invalid",
        "assignedAt": "2026-05-20T08:00:00Z",
        "startedAt": "2026-05-20T09:00:00Z",
        "completedAt": "2026-05-20T13:30:00Z",
        "helpRequestId": 1,
        "title": "Deliver food"
      },
      {
        "id": 4,
        "location": "East",
        "status": "IN_PROGRESS",
        "volunteerEmail": "volunteer@example.invalid",
        "assignedAt": "2026-06-13T10:00:00Z",
        "startedAt": "2026-06-13T12:00:00Z",
        "title": "Sort clothes"
      }
    ]
  },
  volunteers: {
    actor: {
      "role": "NGO",
      "email": "ngo@example.invalid"
    },
    rows: [
      {
        "id": 1,
        "email": "a@example.invalid",
        "available": true,
        "assignedTasks": []
      },
      {
        "id": 2,
        "email": "b@example.invalid",
        "available": false,
        "assignedTasks": [
          "Food",
          "Medical"
        ]
      },
      {
        "id": 3,
        "email": "c@example.invalid",
        "available": false,
        "assignedTasks": [
          "Food"
        ]
      },
      {
        "id": 4,
        "email": "d@example.invalid",
        "available": true,
        "assignedTasks": []
      }
    ]
  },
};
