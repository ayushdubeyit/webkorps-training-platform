import { useEffect, useMemo, useRef, useState } from 'react'
import { Bookmark, BookmarkCheck, Building2, Clock3, CloudSun, Cpu, ExternalLink, Globe2, LoaderCircle, MapPin, Newspaper, Plane, RefreshCw, ShieldAlert, Sparkles, UsersRound } from 'lucide-react'
import { usPulseApi } from '../../../services/platformApi'
import type { UsPulseCity, UsPulseItem, UsPulseQuizAttemptHistory, UsPulseQuizQuestion, UsPulseQuizResult } from '../../../services/apiTypes'
import './timezone-dash.css'

const filters = [
  { value: '', label: 'For you', icon: Globe2, color: 'from-indigo-500 to-sky-400' },
  { value: 'CORPORATE', label: 'Business', icon: Building2, color: 'from-blue-600 to-cyan-400' },
  { value: 'TECHNOLOGY', label: 'Tech', icon: Cpu, color: 'from-violet-600 to-fuchsia-400' },
  { value: 'WEATHER', label: 'Weather', icon: CloudSun, color: 'from-sky-500 to-cyan-300' },
  { value: 'EMERGENCIES', label: 'Alerts', icon: ShieldAlert, color: 'from-rose-600 to-orange-400' },
  { value: 'TIME_ZONES', label: 'City time', icon: Clock3, color: 'from-emerald-600 to-teal-400' },
  { value: 'CORPORATE_CULTURE', label: 'Culture', icon: UsersRound, color: 'from-amber-500 to-pink-400' },
  { value: 'QUIZZES', label: 'Quiz', icon: Sparkles, color: 'from-fuchsia-600 to-violet-400' },
]

function readableError(error: unknown) {
  if (error && typeof error === 'object' && 'response' in error) {
    const response = (error as { response?: { data?: { message?: string } } }).response
    if (response?.data?.message) return response.data.message
  }
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}

function displayDate(value: string | null | undefined) {
  if (!value) return 'Time not provided by source'
  const normalized = /(?:Z|[+-]\d\d:\d\d)$/.test(value) ? value : `${value}Z`
  const date = new Date(normalized)
  if (Number.isNaN(date.getTime())) return value
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(date)
}

function formatInZone(value: string, timeZone: string) {
  return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short', timeZone }).format(new Date(value))
}

function detailsOf(item: UsPulseItem): Record<string, unknown> {
  try { return item.detailsJson ? JSON.parse(item.detailsJson) as Record<string, unknown> : {} } catch { return {} }
}

function isStale(item: UsPulseItem) {
  return item.stale
}

export function UsPulsePage() {
  const [category, setCategory] = useState('')
  const [cityId, setCityId] = useState('')
  const [savedOnly, setSavedOnly] = useState(false)
  const [cities, setCities] = useState<UsPulseCity[]>([])
  const [items, setItems] = useState<UsPulseItem[]>([])
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [bookmarkBusy, setBookmarkBusy] = useState<number | null>(null)
  const [quiz, setQuiz] = useState<UsPulseQuizQuestion | null>(null)
  const [dailyQuizId, setDailyQuizId] = useState<number | null>(null)
  const [quizLibrary, setQuizLibrary] = useState<UsPulseQuizQuestion[]>([])
  const [quizAttempts, setQuizAttempts] = useState<UsPulseQuizAttemptHistory[]>([])
  const [quizCategory, setQuizCategory] = useState('')
  const [quizDifficulty, setQuizDifficulty] = useState('')
  const [quizLoading, setQuizLoading] = useState(false)
  const [selectedOptions, setSelectedOptions] = useState<number[]>([])
  const [quizResult, setQuizResult] = useState<UsPulseQuizResult | null>(null)
  const [quizError, setQuizError] = useState('')
  const sentinel = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const timer = window.setInterval(() => {
      setLoading(true)
      setError('')
      setItems([])
      setPage(0)
      if (category === 'QUIZZES') setQuizLoading(true)
      setRefreshKey((key) => key + 1)
    }, 120_000)
    return () => window.clearInterval(timer)
  }, [category])

  useEffect(() => {
    let live = true
    usPulseApi.cities().then((data) => { if (live) setCities(data) }).catch(() => { if (live) setCities([]) })
    return () => { live = false }
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    usPulseApi.feed({ category: category || undefined, cityId: cityId ? Number(cityId) : undefined,
      bookmarked: savedOnly, page, size: 12 }, controller.signal)
      .then((result) => {
        if (controller.signal.aborted) return
        setItems((current) => page === 0 ? result.content : [...current, ...result.content])
        setHasMore(!result.last)
      })
      .catch((reason: unknown) => { if (!controller.signal.aborted) setError(readableError(reason)) })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [category, cityId, savedOnly, page, refreshKey])

  useEffect(() => {
    if (category !== 'QUIZZES') return
    let live = true
    usPulseApi.dailyQuiz().then((value) => {
      if (!live) return
      setQuiz(value)
      setDailyQuizId(value.id)
      setSelectedOptions([])
      setQuizResult(null)
    }).catch((reason: unknown) => { if (live) setQuizError(readableError(reason)) })
      .finally(() => { if (live) setQuizLoading(false) })
    return () => { live = false }
  }, [category])

  useEffect(() => {
    if (category !== 'QUIZZES') return
    let live = true
    Promise.all([usPulseApi.quizzes({ category: quizCategory || undefined, page: 0, size: 50 }), usPulseApi.quizHistory({ page: 0, size: 8 })])
      .then(([questions, attempts]) => {
        if (!live) return
        setQuizLibrary(questions.content)
        setQuizAttempts(attempts.content)
      })
      .catch(() => { if (live) { setQuizLibrary([]); setQuizAttempts([]) } })
    return () => { live = false }
  }, [category, quizCategory])

  useEffect(() => {
    const target = sentinel.current
    if (!target || !hasMore || loading || error) return
    const observer = new IntersectionObserver((entries) => {
      if (entries[0]?.isIntersecting) {
        setLoading(true)
        setPage((current) => current + 1)
      }
    }, { rootMargin: '480px' })
    observer.observe(target)
    return () => observer.disconnect()
  }, [hasMore, loading, error])

  const activeEmergencies = useMemo(() => items.filter((item) => item.category === 'EMERGENCIES' && !item.stale), [items])

  const changeFilter = (value: string) => {
    setCategory(value)
    setPage(0)
    setItems([])
    setError('')
    setLoading(true)
    if (value === 'QUIZZES') { setQuizLoading(true); setQuizError('') }
  }

  const refresh = () => {
    setError('')
    setItems([])
    setLoading(true)
    setPage(0)
    if (category === 'QUIZZES') { setQuizLoading(true); setQuizError('') }
    setRefreshKey((key) => key + 1)
  }

  const toggleBookmark = async (item: UsPulseItem) => {
    setBookmarkBusy(item.id)
    setError('')
    try {
      if (item.bookmarked) await usPulseApi.removeBookmark(item.id)
      else await usPulseApi.bookmark(item.id)
      if (savedOnly && item.bookmarked) setItems((current) => current.filter((entry) => entry.id !== item.id))
      else setItems((current) => current.map((entry) => entry.id === item.id ? { ...entry, bookmarked: !entry.bookmarked } : entry))
    } catch (reason) { setError(readableError(reason)) }
    finally { setBookmarkBusy(null) }
  }

  const submitQuiz = async () => {
    if (!quiz || selectedOptions.length === 0) return
    setQuizLoading(true)
    setQuizError('')
    try {
      setQuizResult(await usPulseApi.attemptQuiz(quiz.id, selectedOptions))
      usPulseApi.quizHistory({ page: 0, size: 8 }).then((history) => setQuizAttempts(history.content)).catch(() => undefined)
    } catch (reason) { setQuizError(readableError(reason)) }
    finally { setQuizLoading(false) }
  }

  const retry = () => refresh()

  return <main className="mx-auto w-full max-w-6xl px-3 py-5 sm:px-6 sm:py-8 lg:px-8">
    <section className="relative mx-auto mb-6 max-w-3xl overflow-hidden rounded-[2rem] bg-gradient-to-br from-[#172554] via-[#1e40af] to-[#0e7490] px-6 py-7 text-white shadow-lg shadow-blue-950/10 sm:px-9 sm:py-9">
      <div className="pointer-events-none absolute -right-8 -top-20 size-64 rounded-full border-[36px] border-white/5"/><div className="pointer-events-none absolute -bottom-32 right-24 size-64 rounded-full bg-cyan-300/10 blur-2xl"/>
      <div className="relative flex items-end justify-between gap-4"><div><div className="flex items-center gap-2 text-xs font-bold uppercase tracking-[0.2em] text-cyan-200"><Sparkles size={15} aria-hidden="true"/>Your US briefing</div>
        <h1 className="mt-2 text-4xl font-black tracking-tight sm:text-5xl">US Pulse<span className="text-cyan-300">.</span></h1>
        <p className="mt-2 max-w-lg text-sm leading-6 text-blue-100 sm:text-base">The stories, local updates, and quick know-how your team needs—together in one feed.</p></div>
        <button type="button" onClick={retry} aria-label="Refresh feed" className="relative inline-flex size-11 shrink-0 items-center justify-center rounded-full border border-white/20 bg-white/10 text-white backdrop-blur hover:bg-white/20"><RefreshCw size={17} aria-hidden="true"/></button></div>
    </section>

    <TimeZoneDash />

    {activeEmergencies.length > 0 && <div role="status" className="mb-5 flex items-start gap-3 rounded-2xl border border-rose-200 bg-rose-50 p-4 text-rose-950">
      <ShieldAlert size={21} className="mt-0.5 shrink-0 text-rose-700" aria-hidden="true" />
      <div><p className="font-bold">Active official weather alerts are in this feed</p><p className="mt-1 text-sm">Review the issuing authority and source. US Pulse is an awareness tool and does not provide guaranteed or immediate emergency notifications.</p></div>
    </div>}

    <nav className="mx-auto mb-5 max-w-3xl overflow-x-auto rounded-3xl border border-slate-100 bg-white px-3 py-4 shadow-sm sm:px-5" aria-label="US Pulse categories"><div className="flex min-w-max gap-4 sm:gap-6">
      {filters.map((filter) => <button key={filter.value} type="button" aria-pressed={category === filter.value && !savedOnly}
        onClick={() => { setSavedOnly(false); changeFilter(filter.value) }}
        className="group flex w-[4.25rem] shrink-0 flex-col items-center gap-1.5 text-center"><span className={`rounded-full bg-gradient-to-br p-[2px] ${filter.color} ${category === filter.value && !savedOnly ? 'shadow-md shadow-indigo-200' : 'opacity-80 group-hover:opacity-100'}`}><span className="flex size-[3.55rem] items-center justify-center rounded-full border-2 border-white bg-white text-slate-700 transition-transform group-hover:scale-105"><filter.icon size={21} className={category === filter.value && !savedOnly ? 'text-indigo-700' : 'text-slate-600'} aria-hidden="true"/></span></span><span className={`text-[11px] font-semibold ${category === filter.value && !savedOnly ? 'text-indigo-800' : 'text-slate-600'}`}>{filter.label}</span></button>)}
      <button type="button" aria-pressed={savedOnly} onClick={() => { setSavedOnly((current) => !current); setPage(0); setItems([]); setLoading(true); setError('') }} className="group flex w-[4.25rem] shrink-0 flex-col items-center gap-1.5 text-center"><span className={`rounded-full p-[2px] ${savedOnly ? 'bg-gradient-to-br from-amber-500 to-orange-300 shadow-md shadow-amber-100' : 'bg-slate-200 group-hover:bg-amber-300'}`}><span className="flex size-[3.55rem] items-center justify-center rounded-full border-2 border-white bg-white"><Bookmark size={21} className={savedOnly ? 'text-amber-600' : 'text-slate-600'} aria-hidden="true"/></span></span><span className={`text-[11px] font-semibold ${savedOnly ? 'text-amber-800' : 'text-slate-600'}`}>Saved</span></button>
    </div></nav>

    <div className="mx-auto mb-5 flex max-w-3xl flex-wrap items-center gap-2 px-1">
      <MapPin size={16} className="text-indigo-600" aria-hidden="true"/><label htmlFor="pulse-city" className="text-sm font-semibold text-slate-700">Near</label>
      <select id="pulse-city" value={cityId} onChange={(event) => { setCityId(event.target.value); setPage(0); setItems([]); setLoading(true); setError('') }} className="rounded-full border border-slate-200 bg-white px-3 py-2 text-sm font-semibold text-slate-700 outline-none focus:border-brand-primary focus:ring-2 focus:ring-sky-100">
        <option value="">All hubs</option>{cities.map((city) => <option key={city.id} value={city.id}>{city.displayName}</option>)}
      </select>
      {cities.length > 0 && <span className="text-xs text-slate-500">{cities.length} configured US hubs · times use local daylight-saving rules</span>}
    </div>

    {category === 'QUIZZES' && <>
      <DailyQuizCard quiz={quiz} daily={quiz?.id === dailyQuizId} loading={quizLoading} error={quizError} selected={selectedOptions}
        result={quizResult} onSelect={(id) => setSelectedOptions((current) => current.includes(id) ? current.filter((value) => value !== id) : [...current, id])}
        onSubmit={submitQuiz} onRetry={() => { setQuizResult(null); setSelectedOptions([]); setQuizLoading(true); setQuizError(''); setRefreshKey((key) => key + 1) }} />
      <section className="mb-5 rounded-3xl border border-slate-200 bg-white p-5 sm:p-6" aria-labelledby="quiz-library-heading">
        <div className="flex flex-wrap items-end justify-between gap-3"><div><h2 id="quiz-library-heading" className="font-bold text-slate-900">Question library</h2><p className="mt-1 text-sm text-slate-500">Practice curated questions by topic and difficulty.</p></div>
          <div className="flex flex-wrap gap-2"><label className="sr-only" htmlFor="quiz-category">Quiz topic</label><select id="quiz-category" value={quizCategory} onChange={(event) => setQuizCategory(event.target.value)} className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"><option value="">All topics</option><option value="TIME_ZONES">Time zones</option><option value="CORPORATE_CULTURE">Corporate culture</option><option value="PROFESSIONAL_COMMUNICATION">Professional communication</option><option value="TECHNOLOGY">Technology</option><option value="EMERGENCY_AWARENESS">Emergency awareness</option><option value="BUSINESS_HOLIDAYS">Business holidays</option></select>
            <label className="sr-only" htmlFor="quiz-difficulty">Difficulty</label><select id="quiz-difficulty" value={quizDifficulty} onChange={(event) => setQuizDifficulty(event.target.value)} className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm"><option value="">All levels</option><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select></div></div>
        <div className="mt-4 grid gap-2 sm:grid-cols-2">{quizLibrary.filter((entry) => !quizDifficulty || entry.difficulty === quizDifficulty).map((entry) => <button key={entry.id} type="button" onClick={() => { setQuiz(entry); setSelectedOptions([]); setQuizResult(null) }} className={`rounded-xl border p-3 text-left hover:border-violet-300 hover:bg-violet-50 ${quiz?.id === entry.id ? 'border-violet-300 bg-violet-50' : 'border-slate-200'}`}><span className="text-[10px] font-bold uppercase tracking-wide text-violet-700">{entry.category.replaceAll('_', ' ')} · {entry.difficulty}</span><span className="mt-1 block text-sm font-semibold text-slate-800">{entry.questionText}</span></button>)}</div>
      </section>
      <section className="mb-5 rounded-3xl border border-slate-200 bg-white p-5" aria-labelledby="quiz-history-heading"><h2 id="quiz-history-heading" className="font-bold text-slate-900">Your recent attempts</h2>{quizAttempts.length === 0 ? <p className="mt-2 text-sm text-slate-500">Your completed quiz attempts will appear here.</p> : <ul className="mt-3 divide-y divide-slate-100">{quizAttempts.map((attempt) => <li key={attempt.attemptId} className="flex flex-wrap items-center justify-between gap-2 py-2 text-sm"><span className="max-w-2xl text-slate-700">{attempt.questionText}</span><span className={`font-semibold ${attempt.correct ? 'text-emerald-700' : 'text-amber-700'}`}>{attempt.correct ? 'Correct' : 'Review'} · {displayDate(attempt.attemptedAt)}</span></li>)}</ul>}</section>
    </>}
    {category === 'TIME_ZONES' && <TimeZonePanel cities={cities} />}

    {error && <div className="my-5 flex items-start justify-between gap-4 rounded-2xl border border-rose-200 bg-white p-4" role="alert"><div><p className="font-semibold text-rose-800">Could not load the feed</p><p className="mt-1 text-sm text-slate-600">{error}</p></div><button onClick={retry} className="shrink-0 rounded-lg bg-rose-50 px-3 py-2 text-sm font-semibold text-rose-800 hover:bg-rose-100">Retry</button></div>}

    {!error && loading && items.length === 0 && <div className="space-y-4" aria-label="Loading US Pulse feed" aria-busy="true">{[0, 1, 2].map((entry) => <div key={entry} className="animate-pulse rounded-3xl border border-slate-200 bg-white p-6"><div className="h-4 w-28 rounded bg-slate-100"/><div className="mt-4 h-6 w-3/4 rounded bg-slate-100"/><div className="mt-3 h-16 rounded bg-slate-50"/></div>)}</div>}

    {!error && !loading && items.length === 0 && category !== 'QUIZZES' && <div className="rounded-3xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center"><Newspaper className="mx-auto text-slate-300" size={32} aria-hidden="true"/><h2 className="mt-3 text-lg font-bold text-slate-800">Nothing to show yet</h2><p className="mx-auto mt-1 max-w-lg text-sm text-slate-500">There are no cached items for this filter. Live source data is refreshed by the platform in the background; try again in a little while.</p><button onClick={retry} className="mt-4 rounded-xl bg-brand-dark-blue px-4 py-2.5 text-sm font-semibold text-white">Check again</button></div>}

    <div className="mx-auto grid max-w-3xl gap-6">
      {items.map((item) => <FeedCard key={item.id} item={item} busy={bookmarkBusy === item.id} onBookmark={() => void toggleBookmark(item)} />)}
    </div>
    {items.length > 0 && <div ref={sentinel} className="flex min-h-20 items-center justify-center text-sm text-slate-500" aria-live="polite">
      {loading ? <span className="inline-flex items-center gap-2"><LoaderCircle className="animate-spin" size={17} aria-hidden="true"/>Loading more updates…</span> : hasMore ? <button onClick={() => { setLoading(true); setPage((current) => current + 1) }} className="rounded-xl border border-slate-200 bg-white px-4 py-2 font-semibold text-slate-600 hover:bg-slate-50">Load more</button> : 'You’re all caught up'}
    </div>}
  </main>
}

function FeedCard({ item, busy, onBookmark }: { item: UsPulseItem; busy: boolean; onBookmark: () => void }) {
  const emergency = item.category === 'EMERGENCIES'
  const weather = item.category === 'WEATHER'
  const details = detailsOf(item)
  const stale = isStale(item)
  const initials = item.sourceName.trim().split(/\s+/).slice(0, 2).map((part) => part[0]?.toUpperCase()).join('') || 'US'
  const coverStyle = emergency ? 'from-rose-950 via-rose-800 to-orange-700' : weather ? 'from-sky-900 via-blue-700 to-cyan-600' : item.category === 'TECHNOLOGY' ? 'from-violet-950 via-indigo-800 to-fuchsia-700' : item.category === 'CORPORATE_CULTURE' ? 'from-amber-700 via-orange-600 to-pink-600' : 'from-slate-950 via-blue-900 to-indigo-700'
  return <article className={`overflow-hidden rounded-[1.75rem] border bg-white shadow-[0_8px_30px_-20px_rgba(15,23,42,0.4)] ${emergency ? 'border-rose-200' : 'border-slate-100'}`}>
    <header className="flex items-center gap-3 px-4 py-3.5 sm:px-5">
      <span className={`flex size-10 shrink-0 items-center justify-center rounded-full bg-gradient-to-br ${coverStyle} text-xs font-black text-white ring-2 ring-slate-100`}>{initials}</span>
      <div className="min-w-0 flex-1"><p className="truncate text-sm font-bold text-slate-900">{item.sourceName}</p><p className="truncate text-xs text-slate-500">{item.cityName || item.relatedCompany || item.category.replaceAll('_', ' ')}{item.relatedCompany && item.cityName ? ` · ${item.relatedCompany}` : ''}</p></div>
      {stale && <span className="hidden rounded-full bg-amber-50 px-2.5 py-1 text-[10px] font-bold text-amber-800 sm:inline">May be out of date</span>}
      <button type="button" onClick={onBookmark} disabled={busy} aria-label={item.bookmarked ? 'Remove bookmark' : 'Bookmark item'} className="rounded-full p-2 text-slate-500 transition hover:bg-slate-100 disabled:opacity-50">
        {item.bookmarked ? <BookmarkCheck size={19} className="text-indigo-700" aria-hidden="true"/> : <Bookmark size={19} aria-hidden="true"/>}
      </button>
    </header>
    <div className={`relative isolate flex min-h-52 items-end overflow-hidden bg-gradient-to-br ${coverStyle} px-5 py-5 text-white sm:min-h-60 sm:px-7 sm:py-6`}>
      <div className="pointer-events-none absolute -right-10 -top-24 -z-10 size-64 rounded-full border-[30px] border-white/10"/><div className="pointer-events-none absolute -bottom-24 right-28 -z-10 size-48 rounded-full bg-white/10 blur-xl"/>
      <div className="absolute right-5 top-5 flex size-12 items-center justify-center rounded-2xl border border-white/20 bg-white/10 backdrop-blur-sm sm:right-7 sm:top-6">{emergency ? <ShieldAlert size={25}/> : weather ? <CloudSun size={27}/> : <Newspaper size={23}/>}</div>
      <div className="max-w-[85%]"><div className="mb-2 flex flex-wrap items-center gap-2"><span className="rounded-full border border-white/25 bg-white/10 px-2.5 py-1 text-[10px] font-bold uppercase tracking-[0.14em] backdrop-blur">{item.category.replaceAll('_', ' ')}</span>{emergency && <span className="rounded-full bg-white px-2.5 py-1 text-[10px] font-black uppercase tracking-wide text-rose-800">{item.severity ?? 'Official alert'}</span>}</div>
        <h2 className="text-2xl font-black leading-tight tracking-tight sm:text-3xl">{weather && details.temperature !== undefined && <span className="mr-2 whitespace-nowrap text-cyan-200">{String(details.temperature)}°{String(details.temperatureUnit ?? 'F')}</span>}{item.headline}</h2>
        {weather && <p className="mt-1 text-sm font-medium text-blue-100">{String(details.period ?? 'Local forecast')}{details.conditions ? ` · ${String(details.conditions)}` : ''}</p>}</div>
    </div>
    <div className="px-4 py-4 sm:px-5 sm:py-5">
      <p className="whitespace-pre-line text-sm leading-6 text-slate-700">{item.summary}</p>
      {weather && Array.isArray(details.periods) && <div className="mt-4 grid gap-2 sm:grid-cols-3">{(details.periods as Record<string, unknown>[]).slice(1, 4).map((period, index) => <div key={String(period.number ?? index)} className="rounded-2xl bg-sky-50 px-3 py-2.5"><p className="text-xs font-semibold text-sky-800">{String(period.name ?? 'Forecast')}</p><p className="text-sm font-bold text-slate-800">{period.temperature !== undefined ? `${String(period.temperature)}°${String(period.temperatureUnit ?? 'F')}` : ''}</p><p className="text-xs text-slate-600">{String(period.shortForecast ?? '')}</p></div>)}</div>}
      {emergency && <div className="mt-4 grid gap-2 rounded-2xl border border-rose-100 bg-rose-50 p-3 text-xs text-rose-950 sm:grid-cols-2">
        <p><strong>Issued:</strong> {displayDate(item.issuedAt)}</p><p><strong>Expires:</strong> {displayDate(item.expiresAt)}</p>
        {typeof details.area === 'string' && <p><strong>Affected area:</strong> {details.area}</p>}
        {typeof details.issuingAuthority === 'string' && <p><strong>Issuing authority:</strong> {details.issuingAuthority}</p>}
      </div>}
      <div className="mt-4 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3">
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-[11px] text-slate-500"><span>Published {displayDate(item.publishedAt)}</span><span>Checked {displayDate(item.retrievedAt)}</span></div>
        <a href={item.sourceUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1.5 rounded-full bg-indigo-50 px-3 py-1.5 text-xs font-bold text-indigo-800 transition hover:bg-indigo-100">Read story <ExternalLink size={13} aria-hidden="true"/></a>
      </div>
    </div>
  </article>
}

const learningZones = [
  { label: 'Eastern', timeZone: 'America/New_York', standard: 'EST', daylight: 'EDT' },
  { label: 'Central', timeZone: 'America/Chicago', standard: 'CST', daylight: 'CDT' },
  { label: 'Mountain', timeZone: 'America/Denver', standard: 'MST', daylight: 'MDT' },
  { label: 'Pacific', timeZone: 'America/Los_Angeles', standard: 'PST', daylight: 'PDT' },
  { label: 'Alaska', timeZone: 'America/Anchorage', standard: 'AKST', daylight: 'AKDT' },
]

function dateInZone(instant: Date, timeZone: string) {
  const parts = new Intl.DateTimeFormat('en-US', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(instant)
  const part = (key: string) => parts.find((entry) => entry.type === key)?.value ?? ''
  return `${part('year')}-${part('month')}-${part('day')}`
}

function createRandomIstInstant(previous?: Date) {
  const now = new Date()
  const [year, month, day] = dateInZone(now, 'Asia/Kolkata').split('-').map(Number)
  const previousClock = previous ? new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(previous) : ''
  let instant: Date
  let currentClock: string
  do {
    const minutesAfterMidnight = 6 * 60 + Math.floor(Math.random() * 65) * 15
    instant = new Date(Date.UTC(year, month - 1, day) + minutesAfterMidnight * 60_000 - 330 * 60_000)
    currentClock = new Intl.DateTimeFormat('en-GB', { timeZone: 'Asia/Kolkata', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).format(instant)
  } while (currentClock === previousClock)
  return instant
}

function dayRelation(sourceInstant: Date, targetInstant: Date, targetZone: string) {
  const difference = (Date.parse(dateInZone(targetInstant, targetZone)) - Date.parse(dateInZone(sourceInstant, 'Asia/Kolkata'))) / 86_400_000
  return difference === -1 ? 'previous day' : difference === 1 ? 'next day' : 'same day'
}

function zoneClock(instant: Date, timeZone: string) {
  const date = new Intl.DateTimeFormat('en-CA', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit' }).format(instant)
  const time = new Intl.DateTimeFormat('en-US', { timeZone, hour: 'numeric', minute: '2-digit' }).format(instant)
  const parts = new Intl.DateTimeFormat('en-US', { timeZone, timeZoneName: 'short' }).formatToParts(instant)
  return { date, time, abbreviation: parts.find((part) => part.type === 'timeZoneName')?.value ?? '' }
}

function offsetFromIst(instant: Date, timeZone: string) {
  const parts = new Intl.DateTimeFormat('en-US', { timeZone, year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', hourCycle: 'h23' }).formatToParts(instant)
  const value = (key: string) => Number(parts.find((part) => part.type === key)?.value ?? 0)
  const zoneMinutes = (Date.UTC(value('year'), value('month') - 1, value('day'), value('hour'), value('minute')) - instant.getTime()) / 60_000
  return 330 - zoneMinutes
}

function shortOffset(minutes: number) {
  const hours = Math.floor(minutes / 60)
  const remainder = minutes % 60
  return `${hours}h${remainder ? ` ${remainder}m` : ''}`
}

function TimeZoneDash() {
  const [round, setRound] = useState(0)
  const [answer, setAnswer] = useState<string | null>(null)
  const [complete, setComplete] = useState(false)
  const [score, setScore] = useState(0)
  const [sourceInstant, setSourceInstant] = useState(createRandomIstInstant)
  const sourceTime = new Intl.DateTimeFormat('en-US', { timeZone: 'Asia/Kolkata', hour: 'numeric', minute: '2-digit' }).format(sourceInstant)
  const target = learningZones[round]
  const targetClock = zoneClock(sourceInstant, target.timeZone)
  const correct = answer === target.timeZone
  const targetOffset = offsetFromIst(sourceInstant, target.timeZone)
  const options = learningZones.map((zone) => ({ ...zone, clock: zoneClock(sourceInstant, zone.timeZone) }))
  const optionShift = (round * 2 + 1) % options.length
  const answerOptions = [...options.slice(optionShift), ...options.slice(0, optionShift)]

  const next = () => {
    if (round === learningZones.length - 1) { setComplete(true); return }
    setRound((current) => current + 1)
    setSourceInstant((current) => createRandomIstInstant(current))
    setAnswer(null)
  }
  const restart = () => { setRound(0); setSourceInstant((current) => createRandomIstInstant(current)); setAnswer(null); setComplete(false); setScore(0) }

  return <section className="tz-dash mx-auto mb-6 max-w-3xl overflow-hidden rounded-[1.75rem] border border-violet-100 bg-white shadow-sm" aria-labelledby="timezone-dash-title">
    <div className="tz-dash__hero relative overflow-hidden bg-gradient-to-r from-violet-700 via-indigo-700 to-blue-700 px-5 py-4 text-white sm:px-6">
      <div className="relative z-10 flex items-center justify-between gap-3"><div><p className="flex items-center gap-2 text-[10px] font-black uppercase tracking-[0.18em] text-violet-200"><Sparkles className="tz-sparkle" size={13} aria-hidden="true"/>One minute · five zones</p><h2 id="timezone-dash-title" className="mt-1 text-xl font-black">Time Zone Dash</h2></div><span className="tz-dash__counter rounded-full border border-white/20 bg-white/10 px-3 py-1.5 text-xs font-bold">{complete ? '5 / 5' : `${round + 1} / 5`}</span></div>
      <div className="tz-route" role="progressbar" aria-label="Coast-to-coast progress" aria-valuemin={0} aria-valuemax={5} aria-valuenow={complete ? 5 : round}>
        <div className="tz-route__rail"><span className="tz-route__fill" style={{ width: `${complete ? 100 : round * 25}%` }}/></div>
        <span className="tz-route__traveler" style={{ left: `${10 + (complete ? 4 : round) * 20}%` }} aria-hidden="true"><Plane size={15} fill="currentColor"/></span>
        <div className="tz-route__stops">{learningZones.map((zone, index) => <span key={zone.timeZone} className={`tz-route__stop ${complete || index < round ? 'is-passed' : index === round ? 'is-current' : ''}`}><span className="tz-route__dot">{index + 1}</span><span className="tz-route__label">{zone.label}</span></span>)}</div>
      </div>
    </div>
    <div className="p-5 sm:p-6">
      {complete ? <div className="tz-finish relative overflow-hidden py-5 text-center"><div className="tz-confetti" aria-hidden="true">{Array.from({ length: 22 }, (_, index) => <i key={index} style={{ left: `${(index * 47 + 13) % 100}%`, animationDelay: `${(index % 8) * 90}ms`, backgroundColor: ['#22d3ee', '#a78bfa', '#fbbf24', '#fb7185', '#34d399'][index % 5] }}/>)}</div><span className="tz-finish__badge mx-auto flex size-14 items-center justify-center rounded-2xl bg-emerald-50 text-2xl">🎉</span><h3 className="mt-3 text-lg font-black text-slate-900">Coast-to-coast, done!</h3><p className="mt-1 text-sm text-slate-600">You got <strong>{score} of 5</strong>. Run it again to lock in the shortcuts.</p><button type="button" onClick={restart} className="tz-play-again mt-4 rounded-full bg-violet-700 px-5 py-2.5 text-sm font-bold text-white hover:bg-violet-800">Play again</button></div> : <>
        <div className="flex flex-wrap items-center justify-between gap-2"><p className="text-sm font-semibold text-slate-600">Convert <strong className="text-slate-900">{sourceTime} IST</strong> to <strong className="text-violet-800">{target.label}</strong></p><span className="text-xs font-bold text-slate-500">Score {score}</span></div>
        <p className="mt-1 text-xs text-slate-500">New IST time each round · tap the converted local time.</p>
        <div className="mt-3 grid grid-cols-2 gap-2 sm:grid-cols-5">{answerOptions.map((zone, index) => {
          const selected = answer === zone.timeZone
          const isCorrect = zone.timeZone === target.timeZone
          const style = answer ? isCorrect ? 'border-emerald-300 bg-emerald-50 text-emerald-900' : selected ? 'border-rose-300 bg-rose-50 text-rose-900' : 'border-slate-100 bg-slate-50 text-slate-400' : 'border-slate-200 bg-white text-slate-800 hover:border-violet-300 hover:bg-violet-50'
          return <button key={zone.timeZone} type="button" disabled={Boolean(answer)} onClick={() => { setAnswer(zone.timeZone); if (isCorrect) setScore((current) => current + 1) }} aria-label={`Choose ${zone.clock.time}`} style={{ animationDelay: `${index * 65}ms` }} className={`tz-answer rounded-2xl border px-3 py-3 text-center transition ${answer && isCorrect ? 'is-correct' : answer && selected ? 'is-wrong' : ''} ${style}`}><span className="block text-xl font-black">{zone.clock.time}</span></button>
        })}</div>
        {answer ? <div key={`${answer}-${sourceInstant.toISOString()}`} className={`tz-feedback mt-3 flex flex-wrap items-center justify-between gap-3 rounded-2xl p-3 ${correct ? 'tz-feedback--correct bg-emerald-50 text-emerald-950' : 'tz-feedback--wrong bg-amber-50 text-amber-950'}`} role="status"><p className="text-sm"><strong>{correct ? 'That’s it!' : `It’s ${targetClock.time} ${targetClock.abbreviation} (${dayRelation(sourceInstant, sourceInstant, target.timeZone)}).`}</strong> {`${sourceTime} IST − ${shortOffset(targetOffset)} = ${targetClock.time} ${targetClock.abbreviation} (${dayRelation(sourceInstant, sourceInstant, target.timeZone)}).`}<span className="ml-1 text-xs">US daylight saving can shift this shortcut by one hour; this question uses today’s date.</span></p><button type="button" onClick={next} className="shrink-0 rounded-full bg-slate-900 px-4 py-2 text-xs font-bold text-white hover:bg-slate-700">{round === learningZones.length - 1 ? 'Finish' : 'Next zone'}</button></div> : <p className="mt-3 rounded-xl bg-indigo-50 px-3 py-2 text-xs text-indigo-950">Start at Eastern: <strong>IST − {shortOffset(offsetFromIst(sourceInstant, learningZones[0].timeZone))}</strong> for this date. Then subtract one more hour for each step west: <strong>Central → Mountain → Pacific → Alaska.</strong></p>}
      </>}
      <details className="mt-4 rounded-2xl border border-violet-100 bg-violet-50/60 px-4 py-3"><summary className="cursor-pointer text-sm font-bold text-violet-900">Show the 5-zone shortcut</summary><div className="mt-3 grid grid-cols-2 gap-x-4 gap-y-2 sm:grid-cols-5">{options.map((zone) => <div key={zone.timeZone} className="rounded-xl bg-white px-2.5 py-2"><p className="text-[10px] font-bold uppercase tracking-wide text-slate-500">{zone.label} · {zone.clock.abbreviation}</p><p className="text-xs font-black text-slate-800">IST − {shortOffset(offsetFromIst(sourceInstant, zone.timeZone))}</p></div>)}</div><p className="mt-2 text-[11px] leading-5 text-slate-500">This shortcut uses the selected date and time zone rules. During standard time, subtract one extra hour compared with daylight time.</p></details>
    </div>
  </section>
}

function TimeZonePanel({ cities }: { cities: UsPulseCity[] }) {
  return <section className="mb-5 rounded-3xl border border-slate-200 bg-white p-5 sm:p-6" aria-labelledby="time-zone-heading">
    <div className="flex items-start gap-3"><Clock3 className="mt-1 text-brand-primary" size={20} aria-hidden="true"/><div><h2 id="time-zone-heading" className="font-bold text-slate-900">City clocks</h2><p className="mt-1 text-sm text-slate-500">Times come from server-side IANA zones, including daylight-saving changes. Check the date when scheduling across midnight.</p></div></div>
    <div className="mt-4 grid gap-2 sm:grid-cols-2 lg:grid-cols-3">{cities.map((city) => <div key={city.id} className="rounded-xl bg-slate-50 px-3 py-2.5"><p className="text-xs font-semibold text-slate-500">{city.displayName} · {city.timeZone}</p><p className="mt-1 text-sm font-bold text-slate-900">US: {formatInZone(city.currentTime, city.timeZone)}</p><p className="text-xs text-slate-500">India: {formatInZone(city.indiaTime, 'Asia/Kolkata')}</p></div>)}</div>
    <p className="mt-4 rounded-xl border border-sky-100 bg-sky-50 p-3 text-sm text-sky-950"><strong>Meeting tip:</strong> Agree on a city and date first, then use the displayed India conversion when sending an invite. Avoid assuming the US offset is fixed year-round.</p>
  </section>
}

function DailyQuizCard({ quiz, daily, loading, error, selected, result, onSelect, onSubmit, onRetry }: {
  quiz: UsPulseQuizQuestion | null; daily: boolean; loading: boolean; error: string; selected: number[];
  result: UsPulseQuizResult | null; onSelect: (id: number) => void; onSubmit: () => void; onRetry: () => void
}) {
  if (loading && !quiz) return <div className="mb-5 animate-pulse rounded-3xl border border-slate-200 bg-white p-6"><div className="h-5 w-40 rounded bg-slate-100"/><div className="mt-4 h-8 w-3/4 rounded bg-slate-100"/><div className="mt-4 h-10 rounded bg-slate-50"/></div>
  if (error || !quiz) return <div role="alert" className="mb-5 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-950">{error || 'Quiz is not available.'}<button onClick={onRetry} className="ml-3 font-bold underline">Retry</button></div>
  return <section className="mb-5 rounded-3xl border border-violet-200 bg-gradient-to-br from-violet-50 to-white p-5 sm:p-6" aria-labelledby="daily-quiz-heading">
    <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-[0.15em] text-violet-700"><Sparkles size={15} aria-hidden="true"/>{daily ? 'Daily challenge' : 'Practice question'} · {quiz.category.replaceAll('_', ' ')} · {quiz.difficulty}</div>
    <h2 id="daily-quiz-heading" className="mt-3 text-xl font-bold text-slate-900">{quiz.questionText}</h2>
    <p className="mt-1 text-xs text-slate-500">Choose every answer that applies.</p>
    <div className="mt-4 grid gap-2">{quiz.options.map((option) => {
      const correct = result?.correctOptionIds.includes(option.id) ?? false
      const selectedWrong = result && selected.includes(option.id) && !correct
      return <label key={option.id} className={`flex cursor-pointer items-center gap-3 rounded-xl border px-3.5 py-3 text-sm ${result ? correct ? 'border-emerald-300 bg-emerald-50' : selectedWrong ? 'border-rose-300 bg-rose-50' : 'border-slate-200 bg-white' : selected.includes(option.id) ? 'border-violet-300 bg-violet-50' : 'border-slate-200 bg-white hover:bg-slate-50'}`}>
        <input type="checkbox" disabled={Boolean(result)} checked={selected.includes(option.id)} onChange={() => onSelect(option.id)} className="size-4 accent-violet-700"/>{option.optionText}
      </label>
    })}</div>
    {result && <div className={`mt-4 rounded-xl p-3 text-sm ${result.correct ? 'bg-emerald-100 text-emerald-950' : 'bg-amber-100 text-amber-950'}`}><p className="font-bold">{result.correct ? `Correct · ${result.scorePercentage}%` : `Review the answer · ${result.scorePercentage}%`}</p><p className="mt-1">{result.explanation}</p><button onClick={onRetry} className="mt-2 font-semibold underline">Try this question again</button></div>}
    {!result && <button type="button" disabled={selected.length === 0 || loading} onClick={onSubmit} className="mt-4 rounded-xl bg-violet-700 px-4 py-2.5 text-sm font-bold text-white hover:bg-violet-800 disabled:cursor-not-allowed disabled:opacity-50">Submit answer</button>}
  </section>
}
