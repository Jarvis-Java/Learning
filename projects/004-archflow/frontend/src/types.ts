export type SceneNode = { id: string; label: string; kind: string; x: number; y: number; detail: string };
export type SceneEvent = { id: string; from: string; to: string; label: string; durationMs: number; explanation: string };
export type Scene = { version: number; nodes: SceneNode[]; events: SceneEvent[] };
export type Lesson = { id: string; slug: string; title: string; summary: string; category: string; level: string; durationMinutes: number; scene?: Scene };
