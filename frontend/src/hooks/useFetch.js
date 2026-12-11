import { useCallback, useEffect, useRef, useState } from 'react'
import { errMsg } from '../utils/format'

/** Runs an API call, tracks loading/error, and gives a reload() function. */
export default function useFetch(fn, deps = []) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const fnRef = useRef(fn)
  fnRef.current = fn

  const run = useCallback(() => {
    let alive = true
    setLoading(true)
    setError(null)
    fnRef.current()
      .then((r) => alive && setData(r.data))
      .catch((e) => alive && setError(errMsg(e)))
      .finally(() => alive && setLoading(false))
    return () => { alive = false }
  }, [])

  useEffect(() => run(), [run, ...deps]) // eslint-disable-line react-hooks/exhaustive-deps

  return { data, loading, error, reload: run }
}

export function useDebounced(value, ms = 350) {
  const [v, setV] = useState(value)
  useEffect(() => {
    const t = setTimeout(() => setV(value), ms)
    return () => clearTimeout(t)
  }, [value, ms])
  return v
}
