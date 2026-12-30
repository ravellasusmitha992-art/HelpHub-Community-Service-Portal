# HelpHub insights workspace

This release extends the existing role-based React application with interactive, read-only analytics. No database migration or additional npm dependency is required. Existing Spring Boot endpoints remain the authoritative source of data; the browser calculates reports only from API records already returned to the signed-in account.

## Use

1. Start the Spring Boot API and frontend as documented in the project README.
2. Sign in with an existing community member, donor, volunteer, NGO, or administrator account.
3. Select **Insights** from the workspace sidebar.
4. Find a report in the report library. Use the date range, reference date, status, or group search to narrow the output.
5. Compare grouped metrics, sort the detailed table by any column, or export aggregate CSV.
6. Enable date-range comparison for reports with a date field. Specify a baseline date range and reference date.

## Report catalog

- Community requests: lifecycle, categories, location, priority, open aging, pending review, approval queue, intake trend, organization ownership, volunteer coverage, completed categories, high-priority locations and rejected categories.
- Donations: lifecycle, category mix, monthly intake, organization ownership, anonymity, campaign channel, pending and approved types, received types, monetary bands, monetary status and monthly cohorts, unclaimed types.
- Volunteer work: lifecycle, locations, open tasks, available opportunities, assignment aging and cohorts, completion trend, service hours by location, duration, tracking quality, request linkage, organization ownership and assignment-to-start delay.
- Campaigns: lifecycle, locations, date windows, start and end calendars, expired campaigns and future starts.
- Recurring donations: lifecycle, frequency, type, calendar, due schedule, anonymity.
- Pickup appointments: lifecycle, due dates, monthly calendar, time periods, booking cohorts and collected time preferences.
- Notifications: read state, monthly volume, unread aging, read aging.
- NGO volunteers: availability and listed assignment workload.

## Scope and limitations

- Each report is available only to roles that can retrieve its data source. The API remains the security boundary; browser role filtering is defense in depth.
- An NGO may see unclaimed requests, donations or available tasks in addition to its own records, as authorized by existing endpoints.
- A volunteer may see unassigned opportunities and their own assignments; a donor receives their own donations and scheduled pickups.
- The report counts visible, current records, not all platform records. In particular, donor campaign visibility is limited to campaigns returned by the donor API.
- Date filters use UTC calendar dates. The comparison uses current record statuses grouped by dates, not a reconstructed historical snapshot.
- Monetary amounts are recorded numeric units, never payment verification. Currency is not independently stored in the existing data model; do not aggregate mixed-currency historical records.
- Volunteer service time is calculated from valid start and completion timestamps of completed tasks. Missing or inverted timestamps are untracked, not zero.
- CSV output is aggregate-only, escapes formula-like values, and preserves missing values as blank cells.
- No real user data or local H2 database is included in the distributed archive.

## Verification

From the frontend directory run:

    npm ci
    npm test
    npm run build

The existing GitHub Actions workflow executes the expanded frontend tests. Unit cases cover report aggregation, date and status filters, ownership and role constraints, missing values, sorting, CSV, amount validation, duration calculations and cohort comparison.
