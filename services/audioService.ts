import { EmotionType } from "../types";

class AudioService {
    private ctx: AudioContext | null = null;

    private getContext(): AudioContext {
        if (!this.ctx) {
            this.ctx = new (window.AudioContext || (window as any).webkitAudioContext)();
        }
        if (this.ctx.state === 'suspended') {
            this.ctx.resume();
        }
        return this.ctx;
    }

    private playTone(freq: number, type: OscillatorType, dur: number, vol: number = 0.1) {
        try {
            const ctx = this.getContext();
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            
            osc.type = type;
            osc.frequency.setValueAtTime(freq, ctx.currentTime);
            
            gain.gain.setValueAtTime(vol, ctx.currentTime);
            gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + dur);
            
            osc.connect(gain);
            gain.connect(ctx.destination);
            
            osc.start();
            osc.stop(ctx.currentTime + dur);
        } catch (e) {
            console.error("Audio playback failed", e);
        }
    }

    public emitCreation(emotion: EmotionType) {
        if (emotion === 'rage') this.playTone(100, 'sawtooth', 0.5, 0.2);
        else if (emotion === 'triumph') this.playTone(880, 'sine', 0.8, 0.1);
        else this.playTone(440, 'triangle', 0.3); // Resolve
    }

    public emitForging() {
        // A chord for mining
        this.playTone(200, 'square', 1.0, 0.1);
        setTimeout(() => this.playTone(300, 'square', 1.0, 0.1), 100);
        setTimeout(() => this.playTone(400, 'square', 2.0, 0.05), 200);
    }

    public emitEvolution(isApex: boolean = false) {
        // Ascending harmonic sweep for evolutionary breakthroughs
        const baseFreq = isApex ? 528 : 396; // Solfeggio frequencies
        this.playTone(baseFreq, 'triangle', 0.4, 0.15);
        setTimeout(() => this.playTone(baseFreq * 1.25, 'sine', 0.5, 0.12), 120);
        setTimeout(() => this.playTone(baseFreq * 1.5, 'sine', 0.6, 0.15), 240);
        setTimeout(() => this.playTone(baseFreq * 2.0, 'sine', 0.9, isApex ? 0.2 : 0.12), 360);
        if (isApex) {
            setTimeout(() => this.playTone(baseFreq * 2.5, 'triangle', 1.2, 0.18), 480);
        }
    }
    
    public resume() {
        if (this.ctx && this.ctx.state === 'suspended') {
            this.ctx.resume();
        }
    }
}

export const audioService = new AudioService();