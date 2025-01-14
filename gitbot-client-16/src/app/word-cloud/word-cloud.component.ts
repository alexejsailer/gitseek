// src/app/word-cloud/word-cloud.component.ts

import { Component, Input, OnChanges, SimpleChanges, ElementRef, ViewChild, AfterViewInit, OnDestroy, Output, EventEmitter } from '@angular/core';
import * as d3 from 'd3';
import cloud from 'd3-cloud';

interface Word {
  text: string;
  size: number;
  rotate?: number;
  x?: number;
  y?: number;
}

@Component({
  selector: 'app-word-cloud',
  template: `<svg #svg></svg>`,
  styles: [`
    :host {
      display: block;
      width: 100%;
      height: 100%;
    }
    svg {
      width: 100%;
      height: 100%;
    }

    /* Tooltip Styling */
    .tooltip {
      position: absolute;
      text-align: center;
      width: auto;
      height: auto;
      padding: 5px;
      font: 12px sans-serif;
      background: lightsteelblue;
      border: 0px;
      border-radius: 8px;
      pointer-events: none;
      opacity: 0;
      transition: opacity 0.3s;
    }
  `]
})
export class WordCloudComponent implements AfterViewInit, OnChanges, OnDestroy {
  @Input() words: string[] = [];
  @Output() wordClicked: EventEmitter<string> = new EventEmitter<string>();
  @ViewChild('svg', { static: true }) svgRef!: ElementRef<SVGSVGElement>;

  private renderTimeout: any;
  private resizeObserver!: ResizeObserver;

  ngAfterViewInit(): void {
    this.drawWordCloud();
    this.setupResizeObserver();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['words'] && !changes['words'].firstChange) {
      this.drawWordCloud();
    }
  }

  ngOnDestroy(): void {
    if (this.renderTimeout) clearTimeout(this.renderTimeout);
    if (this.resizeObserver) this.resizeObserver.disconnect();
  }

  private drawWordCloud(): void {
    if (this.renderTimeout) clearTimeout(this.renderTimeout);

    // Debounce rendering to prevent excessive updates
    this.renderTimeout = setTimeout(() => {
      const frequencyMap = this.getWordFrequency(this.words);
      const data: Word[] = Object.keys(frequencyMap).map(word => ({
        text: word,
        size: frequencyMap[word] * 10, // Scale word size
      })).slice(0, 100); // Limit to top 100 words

      const svg = d3.select(this.svgRef.nativeElement);
      svg.selectAll('*').remove(); // Clear previous content

      const width = this.svgRef.nativeElement.clientWidth;
      const height = this.svgRef.nativeElement.clientHeight;

      const layout = cloud()
        .size([width, height])
        .words(data)
        .padding(5)
        .rotate(() => (Math.random() > 0.5 ? 90 : 0)) // Randomly rotate words by 0 or 90 degrees
        .font('Impact')
        .fontSize(d => d.size)
        .on('end', words => this.draw(words));

      layout.start();
    }, 300);
  }

  private draw(words: Word[]): void {
    const svg = d3.select(this.svgRef.nativeElement);
    const width = this.svgRef.nativeElement.clientWidth;
    const height = this.svgRef.nativeElement.clientHeight;

    // Create a tooltip div that is hidden by default
    const tooltip = d3.select('body').selectAll('.tooltip').data([null]).join('div')
      .attr('class', 'tooltip');

    svg
      .attr('width', width)
      .attr('height', height)
      .append('g')
      .attr('transform', `translate(${width / 2},${height / 2})`)
      .selectAll('text')
      .data(words)
      .enter().append('text')
      .style('font-family', 'Impact')
      .style('fill', () => `hsl(${Math.random() * 360}, 70%, 50%)`)
      .style('font-size', d => `${d.size}px`)
      .attr('text-anchor', 'middle')
      .attr('transform', d => `translate(${d.x},${d.y}) rotate(${d.rotate})`)
      .text(d => d.text)
      .on('mouseover', function(event, d) {
        tooltip.transition()
          .duration(200)
          .style('opacity', .9);
        tooltip.html(`${d.text} (${d.size / 10} occurrences)`)
          .style('left', (event.pageX) + 'px')
          .style('top', (event.pageY - 28) + 'px');
      })
      .on('mouseout', function() {
        tooltip.transition()
          .duration(500)
          .style('opacity', 0);
      })
      .on('click', (event, d) => {
        this.wordClicked.emit(d.text);
      });
  }

  private getWordFrequency(words: string[]): { [key: string]: number } {
    const freq: { [key: string]: number } = {};
    words.forEach(word => {
      const lower = word.toLowerCase().replace(/[^a-zA-Z0-9]/g, '');
      if (lower.length < 3) return; // Skip short words
      if (freq[lower]) {
        freq[lower]++;
      } else {
        freq[lower] = 1;
      }
    });
    return freq;
  }

  private setupResizeObserver(): void {
    this.resizeObserver = new ResizeObserver(entries => {
      for (let entry of entries) {
        if (entry.target === this.svgRef.nativeElement) {
          this.drawWordCloud();
        }
      }
    });

    this.resizeObserver.observe(this.svgRef.nativeElement);
  }
}
