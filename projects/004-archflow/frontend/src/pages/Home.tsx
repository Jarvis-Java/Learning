import { useEffect, useState } from 'react';
import { ArrowUpRight, Command, Database, Layers3, Network, Radio, ShieldCheck, Sparkles } from 'lucide-react';
import { getLesson, getLessons } from '../services/api';
import { ArchitecturePlayer } from '../components/ArchitecturePlayer';
import type { Lesson } from '../types';
import { Academy } from '../components/Academy';

const fallback: Lesson = { id: 'demo', slug: 'api-gateway-request-flow', title: 'Inside an API Gateway', summary: 'Follow a request through edge routing, authentication, an order service and PostgreSQL.', category: 'API ARCHITECTURE', level: 'FOUNDATION', durationMinutes: 12, scene: { version: 1, nodes: [{ id: 'client', label: 'CLIENT', kind: 'client', x: 8, y: 50, detail: 'Browser or mobile app creates an HTTPS request.' }, { id: 'gateway', label: 'API GATEWAY', kind: 'gateway', x: 35, y: 50, detail: 'Validates credentials, applies rate limits and routes the request.' }, { id: 'service', label: 'ORDER SERVICE', kind: 'service', x: 64, y: 50, detail: 'Executes business rules and coordinates persistence.' }, { id: 'database', label: 'POSTGRESQL', kind: 'database', x: 91, y: 50, detail: 'Stores the order and returns the query result.' }], events: [{ id: 'request', from: 'client', to: 'gateway', label: 'HTTPS request', durationMs: 1200, explanation: 'The client sends an HTTPS request with an access token.' }, { id: 'auth', from: 'gateway', to: 'service', label: 'Authenticated request', durationMs: 1500, explanation: 'The gateway validates the token, checks the rate limit and forwards the request.' }, { id: 'query', from: 'service', to: 'database', label: 'INSERT order', durationMs: 1700, explanation: 'The order service validates the command and persists the order.' }, { id: 'response', from: 'database', to: 'client', label: '201 Created', durationMs: 1800, explanation: 'The service returns the created order and the gateway sends the response to the client.' }] } };
const iconMap = [Network, Database, ShieldCheck, Layers3];
export function Home() {
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [lesson, setLesson] = useState<Lesson>(fallback);
  const [error, setError] = useState('');
  const [loadingLesson, setLoadingLesson] = useState(false);

  useEffect(() => {
    getLessons()
      .then(setLessons)
      .catch(() => setError('API is offline — showing the built-in preview. Start the backend to load lessons from PostgreSQL.'));
    getLesson(fallback.slug).then(setLesson).catch(() => {});
  }, []);

  const openLesson = async (slug: string) => {
    setLoadingLesson(true);
    try {
      const nextLesson = await getLesson(slug);
      setLesson(nextLesson);
      document.getElementById('lesson')?.scrollIntoView({ behavior: 'smooth', block: 'start' });
    } catch {
      setError('Could not load that lesson. The built-in preview is still available.');
    } finally {
      setLoadingLesson(false);
    }
  };

  return <main>
    <header className="site-header">
      <a className="brand" href="#top" aria-label="ARCHFLOW home"><span className="brand-mark"><Command size={18}/></span><span>ARCHFLOW<span className="brand-dot">.</span></span></a>
      <nav aria-label="Primary navigation"><a href="#explore">Explore</a><a href="#method">How it works</a><a href="#academy">DSA & Design Lab</a></nav>
      <a className="header-cta" href="#lesson">Open the lab <ArrowUpRight size={15}/></a>
    </header>
    <section className="hero" id="top">
      <div className="hero-grid"/>
      <div className="hero-copy">
        <div className="eyebrow hero-eyebrow"><span className="eyebrow-line"/> A VISUAL FIELD GUIDE TO SOFTWARE SYSTEMS</div>
        <h1>Make complex<br/>systems <em>click.</em></h1>
        <p className="hero-subtitle">Architecture is easier to understand when you can watch it work. Explore the invisible mechanics behind the software we use every day.</p>
        <div className="hero-actions"><a className="primary-cta" href="#lesson">Explore the first lesson <ArrowUpRight size={17}/></a><span className="hero-note">01 / THE SYSTEMS SERIES</span></div>
      </div>
      <div className="hero-art" aria-hidden="true"><div className="orbit orbit-one"/><div className="orbit orbit-two"/><div className="orbit-core"><span>AF</span></div><div className="orbit-label label-top">REQUEST / 001</div><div className="orbit-label label-bottom">SYSTEMS IN MOTION</div><div className="orbit-node orbit-node-a"/><div className="orbit-node orbit-node-b"/><div className="orbit-node orbit-node-c"/></div>
      <div className="hero-footer"><span>DESIGN · DISTRIBUTED SYSTEMS · ENGINEERING</span><span>SCROLL TO EXPLORE ↓</span></div>
    </section>
    {error && <div className="api-notice">{error}</div>}
    <section className="intro-section" id="method"><div className="section-index">[ 001 — THE APPROACH ]</div><div className="intro-content"><h2>Less diagram.<br/><span>More understanding.</span></h2><p>Skip the static boxes and arrows. ARCHFLOW turns architecture concepts into guided, step-by-step experiences — so you can see where a request goes, what a component does, and why a design decision matters.</p></div></section>
    <section className="explore-section" id="explore">
      <div className="section-heading"><div><div className="section-index">[ 002 — EXPLORE THE SYSTEM ]</div><h2>Understand the<br/><em>moving parts.</em></h2></div><p>Build an intuition for the patterns that keep modern applications reliable, responsive and ready to scale.</p></div>
      <div className="topic-grid">{['Request routing','Data & persistence','Resilience patterns','Distributed systems'].map((title,i)=>{const Icon=iconMap[i];return <article className="topic-card" key={title}><div className="topic-top"><span>0{i+1}</span><Icon size={21}/></div><h3>{title}</h3><p>{['Trace traffic from a client to the service that owns the work.','See how services read, write and cache application data.','Explore retries, timeouts and circuit breakers in action.','Understand how independent components coordinate.'][i]}</p><span className="topic-link">{i === 0 ? 'OPEN LESSON' : 'COMING INTO FOCUS'} <ArrowUpRight size={14}/></span></article>;})}</div>
      {lessons.length > 0 && <div className="lesson-catalog"><div className="catalog-heading"><span className="eyebrow">AVAILABLE LESSONS</span><span>{lessons.length.toString().padStart(2,'0')} IN THE LIBRARY</span></div>{lessons.map((item,index)=><button className={`catalog-item ${item.slug === lesson.slug ? 'active' : ''}`} key={item.slug} onClick={() => openLesson(item.slug)} disabled={loadingLesson}><span className="catalog-index">{(index + 1).toString().padStart(2,'0')}</span><span className="catalog-copy"><strong>{item.title}</strong><small>{item.category} · {item.durationMinutes} MIN</small></span><ArrowUpRight size={18}/></button>)}</div>}
    </section>
    <Academy />\n    <section className="lab-section" id="lesson"><div className="section-heading lab-heading"><div><div className="section-index">[ 003 — INTERACTIVE LAB ]</div><h2>Follow the<br/><em>request.</em></h2></div><div className="lab-meta"><span><Radio size={15}/> GUIDED SIMULATION</span><span><Sparkles size={15}/> FIRST PRINCIPLES</span></div></div><div className="lesson-layout"><div className="lesson-sidebar"><span className="eyebrow">START HERE / 12 MIN</span><h3>{lesson.title}</h3><p>{lesson.summary}</p><div className="lesson-tags"><span>{lesson.category}</span><span>{lesson.level}</span></div><div className="lesson-divider"/><div className="lesson-outcomes"><span className="eyebrow">IN THIS WALKTHROUGH</span><ul><li>What belongs at the edge</li><li>Where authentication happens</li><li>How a service reaches its data</li><li>How the response finds its way back</li></ul></div><div className="lesson-count"><span>LESSON 01</span><span>4 EVENTS · 1 REQUEST</span></div></div>{lesson.scene ? <ArchitecturePlayer scene={lesson.scene}/> : <div className="player panel loading-panel">Loading interactive scene…</div>}</div></section>
    <section className="next-section"><div className="section-index">[ 004 — KEEP EXPLORING ]</div><div className="next-content"><h2>Good systems<br/>are <em>understood.</em></h2><p>One request at a time. One concept at a time. A clearer mental model of the systems you build.</p><a href="#top" className="text-link">BACK TO THE BEGINNING <ArrowUpRight size={15}/></a></div></section>
    <footer className="site-footer"><a className="brand" href="#top"><span className="brand-mark"><Command size={16}/></span> ARCHFLOW<span className="brand-dot">.</span></a><span>AN INDEPENDENT ENGINEERING LEARNING PROJECT</span><span>BUILT TO MAKE SYSTEMS VISIBLE © 2026</span></footer>
    <div className="sr-only">{lessons.length} lessons available from the API.</div>
  </main>;
}
