import { DatePipe } from '@angular/common';
import { Component, computed, input } from '@angular/core';

export interface Point { valeur: number; date: string }

/**
 * Courbe d'une constante vitale (SVG) : axes, graduations, zone critique au-delà du seuil
 * et dernier point qui pulse. Redessinée à chaque nouvelle mesure (affichage en direct).
 */
@Component({
  selector: 'app-courbe',
  imports: [DatePipe],
  template: `
    <svg [attr.viewBox]="'0 0 ' + L + ' ' + H" role="img" [attr.aria-label]="titre() + ' : ' + resume()">
      <defs>
        <linearGradient [attr.id]="'degrade-' + id" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#8cb8a8" stop-opacity="0.45" />
          <stop offset="100%" stop-color="#8cb8a8" stop-opacity="0" />
        </linearGradient>
      </defs>
      @if (zoneHaute(); as z) { <rect class="zone" [attr.x]="G" [attr.y]="HAUT" [attr.width]="L - G - D" [attr.height]="z" /> }
      @if (zoneBasse(); as z) { <rect class="zone" [attr.x]="G" [attr.y]="H - BAS - z" [attr.width]="L - G - D" [attr.height]="z" /> }
      @for (g of graduations(); track g.valeur) {
        <line class="grille" [attr.x1]="G" [attr.x2]="L - D" [attr.y1]="g.y" [attr.y2]="g.y" />
        <text class="axe" [attr.x]="G - 6" [attr.y]="g.y + 3.5" text-anchor="end">{{ g.valeur }}</text>
      }
      @if (trace(); as t) {
        <path [attr.d]="t.aire" [attr.fill]="'url(#degrade-' + id + ')'" />
        <path class="ligne" [attr.d]="t.ligne" />
        <circle class="halo" [attr.cx]="t.x" [attr.cy]="t.y" r="7" />
        <circle class="dernier" [attr.cx]="t.x" [attr.cy]="t.y" r="3.5" />
        <text class="axe" [attr.x]="G" [attr.y]="H - 4">{{ t.debut | date: 'HH:mm' }}</text>
        <text class="axe" [attr.x]="L - D" [attr.y]="H - 4" text-anchor="end">{{ t.fin | date: 'HH:mm:ss' }}</text>
      } @else {
        <text class="axe" [attr.x]="L / 2" [attr.y]="H / 2" text-anchor="middle">En attente des mesures du capteur</text>
      }
    </svg>
  `,
  styles: `
    :host { display: block; }
    svg { width: 100%; height: auto; display: block; }
    .grille { stroke: var(--bordure); stroke-width: 1; }
    .axe { font-size: 10.5px; fill: var(--texte-secondaire); font-family: var(--police); }
    .zone { fill: var(--rouge-pale); }
    .ligne { fill: none; stroke: var(--vert-fonce); stroke-width: 2; stroke-linejoin: round; stroke-linecap: round; }
    .dernier { fill: var(--vert-fonce); stroke: var(--blanc); stroke-width: 1.5; }
    .halo { fill: var(--sauge-clair); animation: pouls 1.8s ease-out infinite; transform-box: fill-box; transform-origin: center; }
    @keyframes pouls { from { transform: scale(0.5); opacity: 0.8; } to { transform: scale(2.2); opacity: 0; } }
    @media (prefers-reduced-motion: reduce) { .halo { animation: none; opacity: 0.3; } }
  `
})
export class Courbe {
  private static compteur = 0;
  protected readonly id = ++Courbe.compteur;

  readonly titre = input('');
  readonly points = input.required<Point[]>();       // de la plus ancienne à la plus récente
  readonly min = input.required<number>();
  readonly max = input.required<number>();
  readonly seuilHaut = input<number | null>(null);    // au-dessus : zone critique
  readonly seuilBas = input<number | null>(null);     // en dessous : zone critique
  readonly pas = input(10);

  protected readonly L = 600;
  protected readonly H = 170;
  protected readonly G = 34;     // marge gauche (graduations)
  protected readonly D = 10;
  protected readonly HAUT = 8;
  protected readonly BAS = 22;   // marge basse (heures)

  private y(valeur: number): number {
    const v = Math.min(this.max(), Math.max(this.min(), valeur));
    return this.HAUT + ((this.max() - v) * (this.H - this.HAUT - this.BAS)) / (this.max() - this.min());
  }

  protected readonly graduations = computed(() => {
    const liste = [];
    for (let v = Math.ceil(this.min() / this.pas()) * this.pas(); v <= this.max(); v += this.pas()) {
      liste.push({ valeur: v, y: this.y(v) });
    }
    return liste;
  });

  protected readonly zoneHaute = computed(() => {
    const s = this.seuilHaut();
    return s === null || s >= this.max() ? 0 : this.y(s) - this.HAUT;
  });

  protected readonly zoneBasse = computed(() => {
    const s = this.seuilBas();
    return s === null || s <= this.min() ? 0 : this.H - this.BAS - this.y(s);
  });

  protected readonly trace = computed(() => {
    const p = this.points();
    if (p.length < 2) return null;
    const debut = new Date(p[0].date).getTime();
    const fin = new Date(p[p.length - 1].date).getTime();
    const largeur = this.L - this.G - this.D;
    const xy = p.map(pt => [
      this.G + (fin === debut ? 0 : ((new Date(pt.date).getTime() - debut) * largeur) / (fin - debut)),
      this.y(pt.valeur)
    ]);
    // courbe lissée (segments de Bézier entre les points)
    let ligne = `M${xy[0][0].toFixed(1)},${xy[0][1].toFixed(1)}`;
    for (let i = 1; i < xy.length; i++) {
      const [x0, y0] = xy[i - 1];
      const [x1, y1] = xy[i];
      const cx = (x0 + x1) / 2;
      ligne += ` C${cx.toFixed(1)},${y0.toFixed(1)} ${cx.toFixed(1)},${y1.toFixed(1)} ${x1.toFixed(1)},${y1.toFixed(1)}`;
    }
    const [x, y] = xy[xy.length - 1];
    const bas = this.H - this.BAS;
    return { ligne, aire: `${ligne} L${x.toFixed(1)},${bas} L${this.G},${bas} Z`, x, y, debut: p[0].date, fin: p[p.length - 1].date };
  });

  protected readonly resume = computed(() => {
    const p = this.points();
    return p.length ? `dernière valeur ${p[p.length - 1].valeur}` : 'aucune mesure';
  });
}
