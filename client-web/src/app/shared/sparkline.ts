import { Component, computed, input } from '@angular/core';

/** Mini-courbe (SVG) des dernières valeurs ; le dernier point pulse pour montrer que la mesure est en direct. */
@Component({
  selector: 'app-sparkline',
  template: `
    <svg [attr.viewBox]="'0 0 ' + largeur + ' ' + hauteur" preserveAspectRatio="none" [class.alerte]="alerte()"
         role="img" [attr.aria-label]="libelle()">
      @if (trace(); as t) {
        <path class="aire" [attr.d]="t.aire" />
        <polyline [attr.points]="t.ligne" />
        <circle class="halo" [attr.cx]="t.x" [attr.cy]="t.y" r="5" />
        <circle [attr.cx]="t.x" [attr.cy]="t.y" r="2.4" />
      }
    </svg>
  `,
  styles: `
    :host { display: block; }
    svg { width: 100%; height: 100%; display: block; overflow: visible; }
    polyline { fill: none; stroke: var(--vert-fonce); stroke-width: 1.6; stroke-linejoin: round; vector-effect: non-scaling-stroke; }
    .aire { fill: var(--menthe-pale); }
    circle { fill: var(--vert-fonce); }
    .halo { fill: var(--sauge-clair); opacity: 0.5; animation: pouls 1.6s ease-out infinite; transform-box: fill-box; transform-origin: center; }
    .alerte polyline { stroke: var(--rouge-texte); }
    .alerte .aire { fill: var(--rouge-pale); }
    .alerte circle { fill: var(--rouge-texte); }
    .alerte .halo { fill: var(--rouge); }
    @keyframes pouls { from { transform: scale(0.6); opacity: 0.7; } to { transform: scale(2); opacity: 0; } }
    @media (prefers-reduced-motion: reduce) { .halo { animation: none; } }
  `
})
export class Sparkline {
  readonly valeurs = input.required<number[]>();
  readonly alerte = input(false);
  readonly libelle = input('');

  protected readonly largeur = 120;
  protected readonly hauteur = 34;

  protected readonly trace = computed(() => {
    const v = this.valeurs();
    if (v.length < 2) return null;
    const min = Math.min(...v) - 2;
    const max = Math.max(...v) + 2;
    const pts = v.map((valeur, i) => [
      (i * this.largeur) / (v.length - 1),
      this.hauteur - 3 - ((valeur - min) * (this.hauteur - 6)) / (max - min)
    ]);
    const ligne = pts.map(([x, y]) => `${x.toFixed(1)},${y.toFixed(1)}`).join(' ');
    const [x, y] = pts[pts.length - 1];
    return { ligne, aire: `M0,${this.hauteur} L${ligne.replaceAll(' ', ' L')} L${this.largeur},${this.hauteur} Z`, x, y };
  });
}
