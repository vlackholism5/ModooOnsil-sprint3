import { useCallback, useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { ApiError, getFilterOptions, getGreenhouses } from '../api/client'
import type { Filters, Greenhouse, PageResponse } from '../api/client'

const emptyFilters: Filters = { greenhouseName: '', greenhouseType: '', coverType: '', mediumType: '' }
const fields: { key: keyof Filters; label: string }[] = [
  { key: 'greenhouseName', label: '온실명' }, { key: 'greenhouseType', label: '온실유형' },
  { key: 'coverType', label: '피복형태' }, { key: 'mediumType', label: '배지형태' },
]

export function Greenhouses({ token, onExpired, onLogout }: { token: string; onExpired: () => void; onLogout: () => void }) {
  const [draft, setDraft] = useState<Filters>(emptyFilters)
  const [filters, setFilters] = useState<Filters>(emptyFilters)
  const [page, setPage] = useState(1)
  const [data, setData] = useState<PageResponse<Greenhouse> | null>(null)
  const [options, setOptions] = useState<Greenhouse[]>([])
  const [optionError, setOptionError] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)
  const handleError = useCallback((err: unknown) => {
    if (err instanceof ApiError && err.status === 401) { onExpired(); return }
    setError(err instanceof ApiError ? err.message : '연결을 확인하고 다시 시도해 주세요.')
  }, [onExpired])

  useEffect(() => {
    const controller = new AbortController()
    getFilterOptions(token, controller.signal).then(result => { setOptions(result); setOptionError(false) }).catch(err => {
      if (!controller.signal.aborted) { if (err instanceof ApiError && err.status === 401) onExpired(); else setOptionError(true) }
    })
    return () => controller.abort()
  }, [token, onExpired, revision])

  useEffect(() => {
    const controller = new AbortController()
    getGreenhouses(token, filters, page, controller.signal).then(result => {
      if (!controller.signal.aborted) setData(result)
    }).catch(err => { if (!controller.signal.aborted) handleError(err) })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [token, filters, page, revision, handleError])

  function prepare() { setLoading(true); setError('') }
  function search(event: FormEvent) { event.preventDefault(); prepare(); setPage(1); setFilters({ ...draft }) }
  function reset() { prepare(); setDraft(emptyFilters); setFilters({ ...emptyFilters }); setPage(1) }

  return <main className="app-shell">
    <header className="topbar"><span className="brand"><span className="brand-mark" aria-hidden="true">✳</span> 모두의온실</span><button className="text-button" onClick={onLogout}>로그아웃</button></header>
    <section className="page-content"><p className="eyebrow">나의 온실</p><h1>온실 정보</h1><p className="page-description">내 온실을 한눈에 살펴보세요.</p>
      <details className="filter-panel"><summary>온실 검색 <span>조건 선택</span></summary><form onSubmit={search}>
        {fields.map(({key, label}) => <div className="filter-field" key={key}><label htmlFor={key}>{label}</label><select id={key} value={draft[key]} onChange={e => setDraft({ ...draft, [key]: e.target.value })}><option value="">전체</option>{[...new Set(options.map(item => item[key]).filter((value): value is string => Boolean(value)))].map(value => <option key={value} value={value}>{value}</option>)}</select></div>)}
        {optionError && <p role="status" className="notice">검색 조건을 불러오지 못했습니다. <button type="button" className="text-button" onClick={() => { prepare(); setRevision(v => v + 1) }}>다시 시도</button></p>}
        <div className="filter-actions"><button type="button" className="secondary-button" onClick={reset}>초기화</button><button type="submit" className="primary-button">검색</button></div>
      </form></details>
      <div className="list-heading"><h2>내 온실</h2>{!loading && !error && data && <span>총 <strong>{data.total}</strong>건</span>}</div>
      {loading ? <p className="status" role="status">온실 목록을 불러오는 중입니다.</p> : error ? <div className="status" role="alert"><p>{error}</p><button className="secondary-button" onClick={() => { prepare(); setRevision(v => v + 1) }}>다시 시도</button></div> : !data?.items.length ? <div className="status"><p>조건에 맞는 온실이 없습니다.</p></div> : <div className="card-list">{data.items.map(house => <article className="greenhouse-card" key={house.greenhouseId}>
        <div className="card-title"><span className="house-icon" aria-hidden="true">⌂</span><div><h3>{house.greenhouseName || '이름 없음'}</h3><p>{house.greenhouseType || '온실 유형 미등록'}</p></div></div>
        <dl><div><dt>피복형태</dt><dd>{house.coverType || '—'}</dd></div><div><dt>동 수</dt><dd>{house.buildingCount != null ? `${house.buildingCount}동` : '—'}</dd></div><div><dt>등록 면적</dt><dd>{house.registeredArea != null ? `${house.registeredArea} ㎡` : '—'}</dd></div><div><dt>배지형태</dt><dd>{house.mediumType || '—'}</dd></div></dl>
      </article>)}</div>}
      {!loading && !error && data && data.totalPages > 1 && <nav className="pagination" aria-label="온실 목록 페이지"><button className="secondary-button" disabled={page <= 1} onClick={() => { prepare(); setPage(page - 1) }}>이전</button><span>{data.page} / {data.totalPages}</span><button className="secondary-button" disabled={page >= data.totalPages} onClick={() => { prepare(); setPage(page + 1) }}>다음</button></nav>}
    </section>
  </main>
}
