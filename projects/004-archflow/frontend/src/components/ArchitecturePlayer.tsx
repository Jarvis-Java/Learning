import { useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ArrowLeft, ArrowRight, Pause, Play, RotateCcw } from 'lucide-react';
import type { Scene, SceneEvent } from '../types';

type Props = { scene: Scene };
const point = (x: number, y: number) => ({ x: 80 + x * 7.4, y: 54 + y * 2.52 });

export function ArchitecturePlayer({ scene }: Props) {
  const [activeIndex, setActiveIndex] = useState(-1);
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const firstNode = scene.nodes.find(node => node.id === scene.events[0]?.from) ?? scene.nodes[0];
  const initialPacket = firstNode ? point(firstNode.x, firstNode.y) : { x: 450, y: 180 };
  const [packet, setPacket] = useState(initialPacket);
  const [progress, setProgress] = useState(0);
  const timeline = useRef<gsap.core.Timeline | null>(null);
  const stepTween = useRef<gsap.core.Tween | null>(null);
  const nodes = useMemo(() => new Map(scene.nodes.map(n => [n.id, n])), [scene]);
  const activeEvent: SceneEvent | undefined = scene.events[activeIndex];

  useEffect(() => {
    stepTween.current?.kill();
    timeline.current?.kill();
    setActiveIndex(-1);
    setPlaying(false);
    setProgress(0);
    setPacket(initialPacket);
    const tl = gsap.timeline({
      paused: true,
      onComplete: () => setPlaying(false),
      onUpdate: () => setProgress(tl.progress()),
    });
    scene.events.forEach((event, index) => {
      const from = nodes.get(event.from); const to = nodes.get(event.to);
      if (!from || !to) return;
      const start = point(from.x, from.y); const end = point(to.x, to.y);
      const progress = { value: 0 };
      tl.addLabel(`event-${index}`);
      tl.call(() => setActiveIndex(index));
      tl.to(progress, { value: 1, duration: event.durationMs / 1000, ease: 'power1.inOut', onUpdate: () => setPacket({ x: start.x + (end.x - start.x) * progress.value, y: start.y + (end.y - start.y) * progress.value }) });
      tl.addLabel(`event-${index}-end`);
      tl.call(() => setPacket(end));
    });
    timeline.current = tl;
    return () => { stepTween.current?.kill(); tl.kill(); };
  }, [scene, nodes]);

  useEffect(() => { if (timeline.current) timeline.current.timeScale(speed); }, [speed]);
  const play = () => {
    stepTween.current?.kill();
    stepTween.current = null;
    if (timeline.current?.progress() === 1) timeline.current.restart();
    else timeline.current?.play();
    setPlaying(true);
  };
  const pause = () => {
    stepTween.current?.kill();
    stepTween.current = null;
    timeline.current?.pause();
    setPlaying(false);
  };
  const replay = () => {
    stepTween.current?.kill();
    stepTween.current = null;
    setActiveIndex(-1);
    setProgress(0);
    setPacket(initialPacket);
    timeline.current?.restart();
    setPlaying(true);
  };
  const goToEvent = (index: number) => {
    const tl = timeline.current;
    if (!tl) return;
    stepTween.current?.kill();
    tl.pause();
    if (index < 0) {
      tl.seek(0);
      setActiveIndex(-1);
      setProgress(0);
      setPacket(initialPacket);
      setPlaying(false);
      return;
    }
    setPlaying(true);
    stepTween.current = tl.tweenTo(`event-${index}-end`, {
      duration: 0.65,
      ease: 'power1.inOut',
      onComplete: () => {
        setActiveIndex(index);
        setPlaying(false);
        stepTween.current = null;
      },
    });
  };
  const step = (direction: number) => {
    const next = Math.max(-1, Math.min(scene.events.length - 1, activeIndex + direction));
    goToEvent(next);
  };
  const selectEvent = (index: number) => {
    goToEvent(index);
  };

  return <section className="player panel" tabIndex={0} onKeyDown={event => {
    if (event.key === 'ArrowLeft') step(-1);
    if (event.key === 'ArrowRight') step(1);
    if (event.key === ' ') { event.preventDefault(); playing ? pause() : play(); }
  }}>
    <div className="player-topline"><div><span className="eyebrow">LIVE SYSTEM TRACE</span><h2>Request lifecycle</h2></div><span className="live-indicator"><i /> SIMULATION READY</span></div>
    <div className="diagram-wrap">
      <svg className="architecture-svg" viewBox="0 0 900 360" role="img" aria-label="Client to API gateway to order service to PostgreSQL request flow">
        <defs><linearGradient id="flowLine" x1="0" x2="1"><stop offset="0%" stopColor="#f49a54"/><stop offset="100%" stopColor="#6bd8cb"/></linearGradient><filter id="glow"><feGaussianBlur stdDeviation="5" result="blur"/><feMerge><feMergeNode in="blur"/><feMergeNode in="SourceGraphic"/></feMerge></filter></defs>
        {scene.events.map((event, i) => { const a = nodes.get(event.from); const b = nodes.get(event.to); if (!a || !b) return null; const p1 = point(a.x,a.y); const p2 = point(b.x,b.y); return <g key={event.id}><path d={`M ${p1.x} ${p1.y} L ${p2.x} ${p2.y}`} className={`flow-path ${activeIndex === i ? 'is-active' : ''}`} /><path d={`M ${p1.x} ${p1.y} L ${p2.x} ${p2.y}`} className="flow-dash" /></g>; })}
        {scene.nodes.map(node => { const p = point(node.x,node.y); const active = activeEvent?.from === node.id || activeEvent?.to === node.id; return <g key={node.id} transform={`translate(${p.x - 58},${p.y - 38})`} className={`diagram-node ${active ? 'node-active' : ''}`}><rect width="116" height="76" rx="13"/><circle cx="58" cy="23" r="6"/><text x="58" y="51" textAnchor="middle">{node.label}</text><text x="58" y="64" textAnchor="middle" className="node-kind">{node.kind.toUpperCase()}</text></g>; })}
        <circle cx={packet.x} cy={packet.y} r="8" className="packet" filter="url(#glow)" />
      </svg>
      <div className="diagram-caption"><span>EDGE REQUEST</span><span>TRUST BOUNDARY</span><span>DATA LAYER</span></div>
    </div>
    <div className="progress-track" aria-label={`${Math.round(progress * 100)} percent complete`}><span style={{ width: `${progress * 100}%` }}/></div>
    <div className="player-controls"><div className="transport"><button className="icon-button" onClick={() => step(-1)} aria-label="Previous step"><ArrowLeft size={17}/></button><button className="play-button" onClick={playing ? pause : play}>{playing ? <Pause size={16} fill="currentColor"/> : <Play size={16} fill="currentColor"/>}{playing ? 'Pause' : 'Play flow'}</button><button className="icon-button" onClick={() => step(1)} aria-label="Next step"><ArrowRight size={17}/></button><button className="icon-button" onClick={replay} aria-label="Replay"><RotateCcw size={16}/></button></div><label className="speed-control">SPEED <select value={speed} onChange={e => setSpeed(Number(e.target.value))}><option value="0.5">0.5×</option><option value="1">1×</option><option value="1.5">1.5×</option><option value="2">2×</option></select></label></div>
    <div className="event-list">{scene.events.map((event, index) => <button key={event.id} onClick={() => selectEvent(index)} className={`event-row ${activeIndex === index ? 'selected' : ''}`}><span className="event-number">0{index + 1}</span><span className="event-name">{event.label}</span><span className="event-state">{activeIndex === index ? 'NOW' : activeIndex > index ? 'DONE' : 'WAITING'}</span></button>)}</div>
    <div className="explanation"><span className="eyebrow">WHAT IS HAPPENING</span><p>{activeEvent?.explanation ?? 'Press play to follow a request through the system. Select a timeline event to inspect each stage.'}</p></div>
  </section>;
}
