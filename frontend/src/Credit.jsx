import { Profile } from './Premium'
import React from 'react'
import { money } from './components'
import { Gauge } from './Portal'
export function Credit({ portal }) {
  const { credit: r, score } = portal
  if (!r) return <Gauge score={score} />
  return <Profile portal={portal} />
}
