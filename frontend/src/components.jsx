import React from 'react'
import { Wifi, Check, Flower, ArrowRight, Eye, EyeOff } from 'lucide-react'
import { limits } from './services/mockApi.mjs'
export const money = (n) => '$' + Number(n).toLocaleString('en-US')
export const logo = (
  <>
    <svg viewBox="0 0 36 36" width="32" height="32" fill="currentColor" aria-hidden="true">
      <path d="M17 31C3 31 2 18 2 8c10 1 15 7 15 16L7 14zM20 29C20 13 23 6 35 3c-1 14-4 22-12 24l6-14zM17 16Q9 7 18 1Q25 8 17 16" />
    </svg>
    Grove
  </>
)
import { benefits } from './services/policy.mjs'
export function Card({ tier, number, holder }) {
  return (
    <div className={'plastic ' + tier}>
      <svg className="art" viewBox="0 0 340 205" preserveAspectRatio="none">
        {Array.from({ length: 60 }, (_, i) => (
          <path
            key={i}
            fill="none"
            stroke="currentColor"
            strokeWidth=".85"
            d={
              'M ' +
              (5 + i * 3) +
              ' 230 C ' +
              (280 - i * 2) +
              ' 170 ' +
              (80 + i * 4) +
              ' ' +
              (-80 + i * 4) +
              ' 380 ' +
              (30 + i * 3)
            }
          />
        ))}
      </svg>
      <div className="brand">{logo}</div>
      <div className="chip">
        <i />
        <Wifi size={23} style={{ transform: 'rotate(90deg)' }} />
      </div>
      <div className="holder">
        {holder || 'Demo Customer'} · {tier}
      </div>
      <div className="cardfoot">
        <span>
          {number
            ? number.includes('•')
              ? number
              : number.match(/.{1,4}/g).join(' ')
            : '••••  ' + { Visa: 4829, Gold: 6731, Platinum: 9052 }[tier]}
        </span>
        <b>VISA</b>
      </div>
    </div>
  )
}
export function Offers({ list, select }) {
  return (
    <div className="offers">
      {list.map((t) => (
        <section key={t}>
          <Card tier={t} />
          <h2>{t}</h2>
          <div className="limit">
            Up to <strong>{money(limits[t])}</strong>
          </div>
          {benefits[t].map((b) => (
            <div className="benefit" key={b}>
              <Check size={17} />
              {b}
            </div>
          ))}
          {select && (
            <button onClick={() => select(t)}>
              Select {t}
              <ArrowRight />
            </button>
          )}
        </section>
      ))}
    </div>
  )
}
export function Field({ id, label, type = 'text', pattern, options, optional = false, ...props }) {
  const [show, toggle] = React.useState(false)
  const [error, setError] = React.useState('')
  const check = (e) => {
    if (e.target.validity)
      setError(
        e.target.validity.valid
          ? ''
          : {
              pan: 'Use ABCDE1234F format.',
              aadhaar: 'Enter 12 digits.',
              mobile: 'Enter 10 digits.',
              postal: 'Enter 6 digits.',
            }[id] || e.target.validationMessage,
      )
  }
  return (
    <label onInput={check} onBlur={check} onInvalid={check}>
      {label}
      {optional ? ' (optional)' : ''}
      {options ? (
        <select name={id} required {...props}>
          <option value="">Select one</option>
          {options.map((x) => (
            <option key={x}>{x}</option>
          ))}
        </select>
      ) : (
        <div className="input">
          <input
            name={id}
            required={!optional}
            type={show ? 'text' : type}
            pattern={pattern}
            {...props}
          />
          {type === 'password' && (
            <button
              type="button"
              className="eye"
              aria-label={show ? 'Hide' : 'Show'}
              onClick={() => toggle(!show)}
            >
              {show ? <EyeOff /> : <Eye />}
            </button>
          )}
        </div>
      )}
      {error && (
        <span className="hint" role="alert">
          {error}
        </span>
      )}
    </label>
  )
}
export const fields = [
  ['firstName', 'First name'],
  ['middleName', 'Middle name'],
  ['lastName', 'Last name'],
  ['mobile', 'Mobile number', '[0-9]{10}'],
  ['email', 'Email address', null, 'email'],
  ['occupation', 'Occupation'],
  ['designation', 'Designation'],
  ['company', 'Company name'],
  ['income', 'Annual income (USD)', null, 'number'],
  ['count', 'Existing credit cards', null, 'number'],
  ['address', 'Address'],
  ['postal', 'PIN code', '[0-9]{6}'],
  ['identity', 'Identity document'],
]
export function Application({ draft, review, submit, edit }) {
  const [job, set] = React.useState(draft.occupation)
  const [step, S] = React.useState(review ? 3 : 0)
  const move = (n) => {
    S(n)
    window.scrollTo(0, 0)
  }
  return (
    <form
      onSubmit={(e) => {
        if (step >= 2) return submit(e)
        e.preventDefault()
        move(step + 1)
      }}
    >
      <div className="steps">
        {['Personal', 'Employment', 'KYC', 'Review'].map((n, i) => (
          <span key={n} className={i <= step ? 'complete' : ''}>
            {i + 1}. {n}
          </span>
        ))}
      </div>
      {['Personal details', 'Professional details', 'KYC details'].map((title, i) => (
        <div key={title} hidden={!review && step !== i}>
          <h2>{title}</h2>
          <div className="grid">
            {fields.slice(i * 5, i * 5 + 5).map(([id, label, p, type]) => {
              if (id === 'identity')
                return review ? (
                  <div key={id}>
                    {draft.documentType}
                    <br />
                    <b>•••• {draft.documentNumber.slice(-4)}</b>
                  </div>
                ) : (
                  <Identity key={id} draft={draft} disabled={i > step} />
                )
              if (
                ['company', 'designation'].includes(id) &&
                !['Employed', 'Self-employed'].includes(job)
              )
                return null
              return review ? (
                <div key={id}>
                  {label}
                  <br />
                  <b>{draft[id] || '—'}</b>
                </div>
              ) : (
                <Field
                  disabled={i > step}
                  key={id}
                  id={id}
                  label={label}
                  defaultValue={draft[id]}
                  optional={id === 'middleName'}
                  type={type}
                  pattern={
                    id === 'mobile' && window.API_BASE
                      ? '[6-9][0-9]{9}'
                      : p || (!type ? ' .*'.trim() + '\\S.*' : undefined)
                  }
                  min={0}
                  step={id === 'income' ? 0.01 : 1}
                  title={p || label}
                  {...(id === 'occupation'
                    ? {
                        options: ['Employed', 'Self-employed', 'Student', 'Retired', 'Unemployed'],
                        onChange: (e) => set(e.target.value),
                      }
                    : {})}
                />
              )
            })}
          </div>
        </div>
      ))}
      {!review && step > 0 && (
        <button className="light" type="button" onClick={() => move(step - 1)}>
          Back
        </button>
      )}
      {review && (
        <>
          <button type="button" className="light" onClick={edit}>
            Edit details
          </button>
          {window.API_BASE && (
            <section className="accountSetup">
              <h2>Create your customer sign-in</h2>
              <p>Use at least 12 characters. This password protects your application and card account.</p>
              <Field id="password" label="Password" type="password" minLength={12} maxLength={72} autoComplete="new-password" />
              <Field id="confirmPassword" label="Confirm password" type="password" minLength={12} maxLength={72} autoComplete="new-password" />
            </section>
          )}
        </>
      )}
      <button>
        {review ? 'Submit application' : step === 2 ? 'Review details' : 'Continue'}
        <ArrowRight />
      </button>
    </form>
  )
}

export function Identity({ draft = {}, disabled = false }) {
  const [doc, set] = React.useState(draft.documentType || '')
  return (
    <div className="identity">
      <Field
        id="documentType"
        label="Identity document type"
        options={['PAN', 'Aadhaar']}
        value={doc}
        disabled={disabled}
        onChange={(e) => set(e.target.value)}
      />
      {doc && (
        <Field
          key={doc}
          id="documentNumber"
          label={doc + ' number'}
          pattern={doc === 'PAN' ? '[A-Z]{5}[0-9]{4}[A-Z]' : '[0-9]{12}'}
          defaultValue={doc === draft.documentType ? draft.documentNumber : ''}
          placeholder={doc === 'PAN' ? 'ABCDE1234F' : '12 digits'}
          autoComplete="off"
          disabled={disabled}
        />
      )}
      <p>
        Use fictional details only. This demo checks format and matches the application record. No
        government verification occurs.
      </p>
    </div>
  )
}
