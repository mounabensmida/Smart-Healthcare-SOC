import { Component, DestroyRef, ElementRef, afterNextRender, inject, input, viewChild } from '@angular/core';

/** Somme de gaussiennes : forme d'un battement (ondes P, Q, R, S et T) selon la phase 0..1 du cycle. */
export function onde(phase: number): number {
  const g = (a: number, centre: number, largeur: number) => a * Math.exp(-((phase - centre) ** 2) / (2 * largeur ** 2));
  return g(0.12, 0.11, 0.025) + g(-0.12, 0.22, 0.008) + g(1, 0.25, 0.01) + g(-0.28, 0.28, 0.01) + g(0.32, 0.46, 0.04);
}

/**
 * Tracé ECG animé comme sur un moniteur de chevet : le tracé défile au rythme de la fréquence cardiaque
 * mesurée par le capteur. Le capteur ne transmet pas d'ECG : la forme de l'onde est SIMULÉE.
 */
@Component({
  selector: 'app-ecg',
  template: `<canvas #toile aria-hidden="true"></canvas>`,
  styles: `
    :host { display: block; position: relative; height: 150px;
      background-color: #284a3d;
      background-image: linear-gradient(rgba(188, 216, 193, 0.07) 1px, transparent 1px),
                        linear-gradient(90deg, rgba(188, 216, 193, 0.07) 1px, transparent 1px);
      background-size: 20px 20px; border-radius: 6px; overflow: hidden; }
    canvas { width: 100%; height: 100%; display: block; }
  `
})
export class Ecg {
  readonly frequence = input<number | null>(null);
  readonly alerte = input(false);

  private readonly toile = viewChild.required<ElementRef<HTMLCanvasElement>>('toile');
  private animation = 0;

  constructor() {
    afterNextRender(() => this.demarrer());
    inject(DestroyRef).onDestroy(() => cancelAnimationFrame(this.animation));
  }

  private demarrer(): void {
    const canvas = this.toile().nativeElement;
    const ctx = canvas.getContext?.('2d');
    if (!ctx) return;   // environnement de test sans canvas
    const ratio = window.devicePixelRatio || 1;
    const largeur = canvas.clientWidth;
    const hauteur = canvas.clientHeight;
    canvas.width = largeur * ratio;
    canvas.height = hauteur * ratio;
    ctx.scale(ratio, ratio);
    ctx.lineWidth = 2;
    ctx.lineJoin = 'round';

    const vitesse = 120;                   // pixels par seconde (défilement)
    const amplitude = hauteur * 0.42;
    const base = hauteur * 0.6;
    let x = 0;
    let phase = 0;
    let precedent: [number, number] | null = null;
    let dernier = performance.now();
    const reduit = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

    const avancer = (dt: number) => {
      const bpm = Math.max(30, Math.min(200, this.frequence() ?? 0)) || 70;
      const pas = Math.max(1, Math.ceil(vitesse * dt));
      ctx.strokeStyle = this.alerte() ? '#e63946' : '#bcd8c1';
      for (let i = 0; i < pas; i++) {
        x += (vitesse * dt) / pas;
        phase = (phase + (dt / pas) * (bpm / 60)) % 1;
        if (x >= largeur) {
          x = 0;
          precedent = null;
        }
        const y = base - amplitude * onde(phase);
        ctx.clearRect(x, 0, 16, hauteur);   // « tête d'écriture » : efface juste devant le tracé
        if (precedent) {
          ctx.beginPath();
          ctx.moveTo(precedent[0], precedent[1]);
          ctx.lineTo(x, y);
          ctx.stroke();
        }
        precedent = [x, y];
      }
    };

    if (reduit) {   // mouvement réduit demandé : un tracé fixe
      avancer(largeur / vitesse);
      return;
    }
    const image = (t: number) => {
      avancer(Math.min(0.05, (t - dernier) / 1000));
      dernier = t;
      this.animation = requestAnimationFrame(image);
    };
    this.animation = requestAnimationFrame(image);
  }
}
