import React from 'react';
import {registrationRoles} from './publicRoutes.js';

export function Brand({onClick,light=false}){
  return <button className={`brand ${light?'brand-light':''}`} type="button" onClick={onClick} aria-label="HelpHub home">
    <span className="brand-mark" aria-hidden="true">♥</span><span>help<span className="brand-accent">hub.</span></span>
  </button>;
}
const roleIcons={USER:'✚',VOLUNTEER:'✳',DONOR:'♡',NGO:'▦'};

function CommunityPreview(){
  return <div className="community-visual" aria-label="Illustration of help request, donation and volunteer coordination">
    <div className="visual-top"><span className="preview-pulse"/> Community workspace <span className="preview-label">Example</span></div>
    <div className="visual-title"><div><span>One place for</span><h3>local impact.</h3></div><div className="visual-orbit" aria-hidden="true">♥</div></div>
    <div className="preview-card">
      <span className="preview-icon request-icon">✚</span><div><strong>Help request</strong><small>Food assistance</small></div><span className="status-pill pending">Pending review</span>
    </div>
    <div className="preview-connector"><span/> NGO coordination <span/></div>
    <div className="preview-card">
      <span className="preview-icon donor-icon">♡</span><div><strong>Donation</strong><small>Essential supplies</small></div><span className="status-pill approved">Approved</span>
    </div>
    <div className="preview-connector"><span/> Volunteer assignment <span/></div>
    <div className="preview-card">
      <span className="preview-icon volunteer-icon">✳</span><div><strong>Community task</strong><small>Deliver meal kits</small></div><span className="status-pill completed">Completed</span>
    </div>
    <div className="visual-bottom"><span className="visual-avatars" aria-hidden="true"><i>R</i><i>A</i><i>M</i></span><div><strong>Connected, not alone.</strong><small>Neighbors · donors · volunteers · NGOs</small></div></div>
  </div>;
}
export default function PublicSite({navigate}){
  return <div className="public-site">
    <nav className="public-nav">
      <Brand onClick={()=>{window.scrollTo({top:0,behavior:'smooth'})}}/>
      <div className="public-links"><a href="#how-it-works">How it works</a><a href="#roles">Get involved</a><a href="#faq">FAQ</a></div>
      <div className="public-actions"><button className="button-quiet" onClick={()=>navigate('login')}>Sign in</button><button className="primary" onClick={()=>navigate('register')}>Join HelpHub <span aria-hidden="true">↗</span></button></div>
    </nav>
    <main className="public-main">
      <section className="landing-hero">
        <div className="landing-copy">
          <span className="eyebrow landing-eyebrow"><span/> Community support, connected</span>
          <h1>Small acts.<br/> <em>Real change.</em></h1>
          <p>HelpHub brings people, donors, volunteers, and organizations together to make local help easier to find and deliver.</p>
          <div className="landing-actions"><button onClick={()=>navigate('register','USER')} className="primary large">Request help <span aria-hidden="true">→</span></button><button className="secondary large" onClick={()=>navigate('register','VOLUNTEER')}>Become a volunteer</button></div>
          <div className="landing-note"><span className="checkmark">✓</span> Track requests, contributions and community work in one place.</div>
        </div>
        <CommunityPreview/>
      </section>
      <section className="roles-section" id="roles">
        <div className="section-intro"><div><p className="eyebrow">Get involved</p><h2>There’s a place for everyone.</h2></div><p>Choose an account based on how you want to participate. Each role has a dedicated dashboard.</p></div>
        <div className="role-cards">{Object.entries(registrationRoles).map(([role,info])=><article key={role} className={`role-card role-${role.toLowerCase()}`}>
          <span className="role-icon" aria-hidden="true">{roleIcons[role]}</span><h3>{info.title}</h3><p>{info.description}</p>
          <button className="link-button" onClick={()=>navigate('register',role)}>Get started <span aria-hidden="true">↗</span></button>
        </article>)}</div>
      </section>
      <section className="how-section" id="how-it-works">
        <div className="how-heading"><p className="eyebrow">How it works</p><h2>From asking to helping.</h2><p>A clear process keeps everyone informed as community support moves forward.</p></div>
        <div className="how-steps">
          <article><span>01</span><div><h3>Create an account</h3><p>Join in the role that suits you and access your personal workspace.</p></div></article>
          <article><span>02</span><div><h3>Find or offer support</h3><p>Raise a request, record a donation, join a campaign or accept a volunteer task.</p></div></article>
          <article><span>03</span><div><h3>Follow the progress</h3><p>See status updates, manage assignments, and view your contribution history.</p></div></article>
        </div>
      </section>
      <section className="faq-section" id="faq"><div><p className="eyebrow">Frequently asked questions</p><h2>Good to know.</h2></div>
        <div className="faq-list">
          <details><summary>Can anyone register?</summary><p>People seeking help, donors, volunteers and NGOs can register. Administrator accounts are provisioned separately.</p></details>
          <details><summary>Does HelpHub charge my bank account?</summary><p>No. Donations and campaign contributions are records of pledged or received resources. There is no payment gateway or automated debit.</p></details>
          <details><summary>How do I know my request is progressing?</summary><p>Open My Requests to see whether a request is pending, approved, completed, rejected or cancelled.</p></details>
          <details><summary>Can I schedule an item donation pickup?</summary><p>Yes. Donors can schedule or reschedule eligible non-monetary donations. The assigned NGO can record a collection.</p></details>
        </div></section>
      <section className="join-section"><div><h2>Make your next act count.</h2><p>Start your HelpHub journey today.</p></div><button className="primary large" onClick={()=>navigate('register')}>Create an account <span aria-hidden="true">→</span></button></section>
    </main>
    <footer className="public-footer"><Brand onClick={()=>window.scrollTo({top:0,behavior:'smooth'})}/><p>Community service, made simple.</p><button className="button-quiet" onClick={()=>navigate('login')}>Sign in</button></footer>
  </div>;
}
