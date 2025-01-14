// src/types/d3-cloud.d.ts

declare module 'd3-cloud' {
    interface Word {
      text: string;
      size: number;
      rotate?: number;
      x?: number;
      y?: number;
    }
  
    interface Layout {
      size(size: [number, number]): Layout;
      words(words: Word[]): Layout;
      padding(padding: number): Layout;
      rotate(rotate: () => number): Layout;
      font(font: string): Layout;
      fontSize(fontSize: (word: Word) => number): Layout;
      on(event: 'end', callback: (words: Word[]) => void): Layout;
      start(): void;
    }
  
    function cloud(): Layout;
  
    export default cloud;
  }
  