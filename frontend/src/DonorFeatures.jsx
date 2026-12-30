import React from 'react';
import PickupEditor,{localDate} from './PickupEditor.jsx';

export default function DonorFeatures({
  role,
  tab,
  donorLoading,
  recurringDonations,
  activeCampaigns,
  donorPickups,
  donations,
  recurringForm,
  setRecurringForm,
  donorAnonymous,
  setDonorAnonymous,
  campaignAmounts,
  setCampaignAmounts,
  pickupForms,
  setPickupForms,
  createRecurring,
  changeRecurring,
  contributeToCampaign,
  createPickup,
  cancelPickup,
  reschedulePickup
}) {
  if (role !== 'DONOR') return null;

  if (tab === 'Make Donation') {
    return <div className="panel donor-anonymous-setting">
      <label>
        <input
          type="checkbox"
          checked={donorAnonymous}
          onChange={event => setDonorAnonymous(event.target.checked)}
        />
        Hide my identity from public donation displays
      </label>
      <small>Your name remains available to authorized donation processors.</small>
    </div>;
  }

  if (tab === 'Recurring Donations') {
    return <>
      <h2>My recurring donations</h2>
      <form onSubmit={createRecurring}>
        <select
          value={recurringForm.donationType}
          onChange={event => setRecurringForm({ ...recurringForm, donationType: event.target.value })}
        >
          {['Food', 'Clothes', 'Money', 'Medical supplies', 'Books'].map(type =>
            <option key={type}>{type}</option>
          )}
        </select>
        <input
          placeholder="Donation amount or item details"
          required
          value={recurringForm.itemOrAmount}
          onChange={event => setRecurringForm({ ...recurringForm, itemOrAmount: event.target.value })}
        />
        <select
          value={recurringForm.frequency}
          onChange={event => setRecurringForm({ ...recurringForm, frequency: event.target.value })}
        >
          <option value="WEEKLY">Weekly</option>
          <option value="MONTHLY">Monthly</option>
        </select>
        <label>First donation date
          <input
            type="date"
            min={localDate()}
            required
            value={recurringForm.startDate}
            onChange={event => setRecurringForm({ ...recurringForm, startDate: event.target.value })}
          />
        </label>
        <label>
          <input
            type="checkbox"
            checked={recurringForm.anonymous}
            onChange={event => setRecurringForm({ ...recurringForm, anonymous: event.target.checked })}
          />
          Hide my identity from public displays
        </label>
        <button className="primary" disabled={donorLoading}>
          {donorLoading ? 'Saving…' : 'Schedule donation'}
        </button>
      </form>
      <div className="panel">
        {donorLoading ? <p>Loading recurring donations…</p> : recurringDonations.length === 0
          ? <p>No recurring donations scheduled.</p>
          : recurringDonations.map(schedule =>
            <div className="item" key={schedule.id}>
              <div>
                <b>{schedule.donationType} · {schedule.itemOrAmount}</b>
                <p>{schedule.frequency.toLowerCase()} · Next date: {schedule.nextScheduledDate}</p>
                <small>Status: {schedule.status}</small>
              </div>
              {schedule.status === 'ACTIVE' &&
                <button disabled={donorLoading} onClick={() => changeRecurring(schedule.id, 'PAUSED')}>Pause</button>}
              {schedule.status === 'PAUSED' &&
                <button disabled={donorLoading} title="Resume at the next future scheduled date; missed dates are skipped" onClick={() => changeRecurring(schedule.id, 'ACTIVE')}>Resume</button>}
              {schedule.status !== 'CANCELLED' &&
                <button disabled={donorLoading} onClick={() => changeRecurring(schedule.id, 'CANCELLED')}>Cancel</button>}
            </div>
          )}
      </div>
    </>;
  }

  if (tab === 'Campaigns') {
    return <>
      <h2>Active campaigns</h2>
      {donorLoading ? <div className="panel"><p>Loading active campaigns…</p></div>
        : activeCampaigns.length === 0 ? <div className="panel"><p>No active campaigns are available.</p></div>
          : activeCampaigns.map(campaign =>
            <div className="panel" key={campaign.id}>
              <h3>{campaign.title}</h3>
              <p>{campaign.description}</p>
              <p>{campaign.location}</p>
              <small>{campaign.startDate} – {campaign.endDate}</small>
              <form onSubmit={event => contributeToCampaign(campaign.id, event)}>
                <input
                  type="number"
                  min="0.01"
                  step="0.01"
                  required
                  placeholder="Contribution amount"
                  value={campaignAmounts[campaign.id] || ''}
                  onChange={event => setCampaignAmounts({
                    ...campaignAmounts,
                    [campaign.id]: event.target.value
                  })}
                />
                <label>
                  <input
                    type="checkbox"
                    checked={donorAnonymous}
                    onChange={event => setDonorAnonymous(event.target.checked)}
                  />
                  Hide my identity from public displays
                </label>
                <button className="primary" disabled={donorLoading}>Contribute</button>
              </form>
            </div>
          )}
    </>;
  }

  if (tab === 'Pickup Scheduling') {
    const itemDonations = donations.filter(donation =>
      donation.donationType !== 'Money'
      && (donation.status === 'PENDING' || donation.status === 'APPROVED'));
    return <>
      <h2>Donation pickups</h2>
      {donorLoading ? <div className="panel"><p>Loading your pickup schedules…</p></div>
        : itemDonations.length === 0 ? <div className="panel"><p>No eligible item donations are available for pickup.</p></div>
          : itemDonations.map(donation => {
            const activePickup = donorPickups.find(pickup =>
              pickup.donationId === donation.id && pickup.status === 'SCHEDULED');
            const form = pickupForms[donation.id] || { address: '', preferredDate: '', preferredTime: '' };
            return <div className="panel" key={donation.id}>
              <b>Donation #{donation.id} · {donation.donationType}</b>
              <p>{donation.itemOrAmount}</p>
              {activePickup
                ? <div className="item">
                  <div>
                    <b>Pickup scheduled</b>
                    <p>{activePickup.address}</p>
                    <small>{activePickup.preferredDate} at {activePickup.preferredTime}</small>
                  </div>
                  <PickupEditor pickup={activePickup} onSave={reschedulePickup} busy={donorLoading}/>
                  <button disabled={donorLoading} onClick={() => cancelPickup(activePickup.id)}>Cancel pickup</button>
                </div>
                : <form onSubmit={event => createPickup(donation.id, event)}>
                  <input
                    placeholder="Pickup address"
                    required
                    maxLength="500"
                    value={form.address}
                    onChange={event => setPickupForms({
                      ...pickupForms,
                      [donation.id]: { ...form, address: event.target.value }
                    })}
                  />
                  <label>Preferred date
                    <input
                      type="date"
                      min={localDate()}
                      required
                      value={form.preferredDate}
                      onChange={event => setPickupForms({
                        ...pickupForms,
                        [donation.id]: { ...form, preferredDate: event.target.value }
                      })}
                    />
                  </label>
                  <label>Preferred time
                    <input
                      type="time"
                      required
                      value={form.preferredTime}
                      onChange={event => setPickupForms({
                        ...pickupForms,
                        [donation.id]: { ...form, preferredTime: event.target.value }
                      })}
                    />
                  </label>
                  <button className="primary" disabled={donorLoading}>Schedule pickup</button>
                </form>}
            </div>;
          })}
      <div className="panel">
        <h3>Pickup history</h3>
        {donorPickups.length === 0 ? <p>No pickups scheduled yet.</p>
          : donorPickups.map(pickup =>
            <p key={pickup.id}>
              Donation #{pickup.donationId} · {pickup.preferredDate} {pickup.preferredTime} · {pickup.status}
            </p>
          )}
      </div>
    </>;
  }

  return null;
}
