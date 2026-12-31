import React, { useState } from 'react'
import { Mail, CheckCircle2, XCircle } from 'lucide-react'
import { simulatedMail, expireOTP } from './services/api'
import { Card, money } from './components'
import { Credit } from './Credit'
import { Recommend } from './Lab'
export function Mailbox({ page, onExpire }) {
  const m = simulatedMail()
  if (!m) return null
  return (
    <details className="letter" key={m.value}>
      <summary>
        <Mail size={18} />
        Open simulated email
      </summary>
      <p>To {m.to}</p>
      <p>{m.subject}</p>
      <code>{m.value}</code>
      <p>Local simulation only. No message was sent.</p>
      {page === 'otp' && (
        <button
          className="light"
          type="button"
          onClick={() => {
            expireOTP()
            onExpire()
          }}
        >
          Simulate OTP expiry
        </button>
      )}
    </details>
  )
}
export function Decision({ portal, select }) {
  const dialog = React.useRef()
  const [choice, set] = useState(null)
  const { decision: d, eligible } = portal
  return (
    <>
      <Credit portal={portal} />
      <section className="verdict">
        <h2>{portal.status}</h2>
        <small>{d.mode === 'exact' ? 'EXACT HACKATHON POLICY' : 'MULTI-CARD POLICY'}</small>
        <p>{d.reason || 'Compare your offers and confirm one card to issue.'}</p>
      </section>
      {eligible.length > 0 && <Recommend portal={portal} />}
      <div className="offers choices">
        {d.cards.map((v) => (
          <section key={v.tier}>
            <Card tier={v.tier} />
            <h2>{v.tier}</h2>
            <div className="limit">Maximum limit · {money(v.limit)}</div>
            {v.benefits.map((t) => (
              <p key={t}>{t}</p>
            ))}
            <b className="benefit">
              {v.allowed ? <CheckCircle2 size={18} /> : <XCircle size={18} />}
              {v.allowed ? 'Eligible' : 'Unavailable'}
            </b>
            <p>{v.reason}</p>
            {v.allowed && (
              <button
                onClick={() => {
                  set(v)
                  dialog.current.showModal()
                }}
              >
                Select {v.tier}
              </button>
            )}
          </section>
        ))}
      </div>
      <dialog ref={dialog} className="issueCard" aria-label="Confirm card selection">
        {choice && (
          <>
            <h2>Issue {choice.tier}?</h2>
            <p>
              Credit limit · {money(choice.limit)}. You can issue one card for this application.
            </p>
            <button
              onClick={() => {
                dialog.current.close()
                select(choice.tier)
              }}
            >
              Confirm card
            </button>
            <button className="light" onClick={() => dialog.current.close()}>
              Cancel
            </button>
          </>
        )}
      </dialog>
    </>
  )
}
