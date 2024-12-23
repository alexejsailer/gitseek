class RGB {
	r: number;
	g: number;
	b: number;

	constructor(r: number, g: number, b: number) {
		this.r = r;
		this.g = g;
		this.b = b;
	}
}

class HSL {
	h: number;
	s: number;
	l: number;

	constructor(h: number, s: number, l: number) {
		this.h = h;
		this.s = s;
		this.l = l;
	}
}

export class ChartColors {

	public randomScalingFactor(): number {
		return Math.round(Math.random() * 100);
	}

	public randomColorFactor(): number {
		return Math.round(Math.random() * 255);
	}

	public strHash(str: string): number {
		let hash = 0;
		if (str.length === 0) {
			return hash;
		}
		for (let _i = 0; _i < str.length; _i++) {
			const char = str.charCodeAt(_i);
			hash = ((hash << 5) - hash) + char;
			hash = hash & hash;
		}
		return hash;
	}

	public intToRGB(value, alpha, max: number): string {
		const valueAsPercentageOfMax = value / max;
		const MAX_RGB_INT = 16600000;
		const valueFromMaxRgbInt = Math.floor(MAX_RGB_INT * valueAsPercentageOfMax);
		const blue = Math.floor(120 + valueFromMaxRgbInt % 86) + 35;
		const green = Math.floor(120 + (valueFromMaxRgbInt / 256) % 86) + 35;
		const red = Math.floor(120 + (valueFromMaxRgbInt / 256 / 256) % 86) + 35;
		const hsl = this.rgbToHsl(red, green, blue);
		hsl.h = hsl.h * 1.3;
		hsl.s = hsl.s * 2.0;
		hsl.l = hsl.l * 0.90;
		const rgb = this.hslToRGB(hsl);
		return 'rgba(' + rgb.r + ',' + rgb.g + ',' + rgb.b + ',' + alpha + ')';
	}


	public hue2rgb(p: number, q: number, t: number): number {
		if (t < 0) {
			t += 1;
		}
		if (t > 1) {
			t -= 1;
		}
		if (t < 1 / 6) {
			return p + (q - p) * 6 * t;
		}
		if (t < 1 / 2) {
			return q;
		}
		if (t < 2 / 3) {
			return p + (q - p) * (2 / 3 - t) * 6;
		}
		return p;
	}


	public hslToRGB(hsl: HSL): RGB {
		let r, g, b;
		if (hsl.s === 0) {
			r = g = b = hsl.l;
		} else {
			const q = hsl.l < 0.5 ? hsl.l * (1 + hsl.s) : hsl.l + hsl.s - hsl.l * hsl.s;
			const p = 2 * hsl.l - q;
			r = this.hue2rgb(p, q, hsl.h + 1 / 3);
			g = this.hue2rgb(p, q, hsl.h);
			b = this.hue2rgb(p, q, hsl.h - 1 / 3);
		}
		const rgb = new RGB(Math.round(r * 255), Math.round(g * 255), Math.round(b * 255));
		return rgb;
	}


	public rgbToHsl(r: number, g: number, b: number): HSL {
		r /= 255, g /= 255, b /= 255;
		const maxColor = Math.max(r, g, b);
		const minColor = Math.min(r, g, b);
		const l = (maxColor + minColor) / 2.0;
		let s = 0;
		let h = 0;
		if (maxColor === minColor) {
			h = s = 0.0;
		} else {
			const d = (maxColor - minColor);
			s = (l > 0.5) ? d / (2.0 - maxColor - minColor) : d / (maxColor + minColor);
			if (r > g && r > b) {
				h = (g - b) / d + (g < b ? 6.0 : 0.0);
			} else {
				if (g > b) {
					h = (b - r) / d + 2.0;
				} else {
					h = (r - g) / d + 4.0;
				}
			}
			h /= 6.0;
		}
		const hsl = new HSL(h, s, l);
		return hsl;
	}
}
