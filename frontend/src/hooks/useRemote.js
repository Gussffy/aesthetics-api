import { useEffect, useState } from 'react'
import { request } from '../api'

export function useRemote(path) {
  const [revision, setRevision] = useState(0)
  const [result, setResult] = useState(null)

  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    request(path, { signal: controller.signal }).then(
      (data) => { if (!controller.signal.aborted) setResult({ path, revision, data }) },
      (error) => { if (!controller.signal.aborted) setResult({ path, revision, error }) },
    )
    return () => controller.abort()
  }, [path, revision])

  const current = result && result.path === path && result.revision === revision ? result : null
  return {
    data: current?.data,
    error: current?.error,
    loading: Boolean(path && !current),
    reload: () => setRevision(n => n + 1),
    replace: update => setResult(previous => previous?.data ? { ...previous, data: update(previous.data) } : previous),
  }
}
