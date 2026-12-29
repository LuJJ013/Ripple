// Original environmental sounds only. No audio is requested or played before consent.
class Ambience {
  constructor() {
    this.enabled = false
    this.bands = []
  }

  init() {
    const ctx = this.ctx = new AudioContext()
    this.master = ctx.createGain()
    this.master.gain.value = 0
    this.master.connect(ctx.destination)
    const noise = this.noise = ctx.createBuffer(1,ctx.sampleRate*6,ctx.sampleRate)
    const samples = noise.getChannelData(0)
    for (let i=0;i<samples.length;i++) samples[i] = Math.random()*2-1
    for (const freq of [180,780,3500]) {
      const source = ctx.createBufferSource()
      source.buffer = noise
      source.loop = true
      const band = ctx.createBiquadFilter()
      band.type = 'bandpass'
      band.frequency.value = freq
      band.Q.value = .65
      const gain = ctx.createGain()
      gain.gain.value = 0
      source.connect(band).connect(gain).connect(this.master)
      source.start(0,Math.random()*5)
      this.bands.push(gain)
    }
  }

  async toggle() {
    if (!this.ctx) this.init()
    if (this.enabled) {
      this.enabled = false
      this.master.gain.setTargetAtTime(0,this.ctx.currentTime,.03)
      setTimeout(()=>{if (!this.enabled) this.ctx.suspend()},180)
    } else {
      await this.ctx.resume()
      this.enabled = true
      this.master.gain.setTargetAtTime(.58,this.ctx.currentTime,.2)
      this.nextBird = this.ctx.currentTime+.4
    }
    return this.enabled
  }

  update({rain,minute,zoom,opening}) {
    if (!this.enabled) return
    const now = this.ctx.currentTime
    if (now<this.nextUpdate) return
    this.nextUpdate = now+.12
    const day = minute>=340 && minute<=1120
    const breeze = .5+.2*Math.sin(now*.54)+.27*Math.sin(now*.21)
    const levels = [.095+breeze*.055, .014+.12*rain+breeze*.014, .002+.042*rain]
    this.bands.forEach((band,i)=>{
      // With the window open, less of the higher-frequency street and rain
      // noise is filtered out by the glass, even back at the desk.
      const level = levels[i]*(1+zoom*.35)*(1+opening*(.28+i*.48))*(day || rain>.2 ? 1 : .63)
      band.gain.setTargetAtTime(level,now,.28)
    })
    if (rain>.4 && Math.random()<.55) this.tap(500+Math.random()*1700,.035,.1)
    if (day && rain<.25 && now>=this.nextBird) {
      this.nextBird = now+5+Math.random()*12
      const freq = 2550+Math.random()*700
      this.chirp(now,freq)
      this.chirp(now+.19,freq*.93)
    }
  }

  envelope(source,start,level,length) {
    const gain = this.ctx.createGain()
    gain.gain.setValueAtTime(0,start)
    gain.gain.linearRampToValueAtTime(level,start+.009)
    gain.gain.exponentialRampToValueAtTime(.00001,start+length)
    source.connect(gain).connect(this.master)
  }

  chirp(start,freq) {
    const bird = this.ctx.createOscillator()
    bird.frequency.setValueAtTime(freq,start)
    bird.frequency.exponentialRampToValueAtTime(freq*1.32,start+.055)
    bird.frequency.exponentialRampToValueAtTime(freq*.84,start+.14)
    this.envelope(bird,start,.017,.19)
    bird.start(start)
    bird.stop(start+.2)
  }

  tap(freq,level,length,delay=0) {
    if (!this.enabled) return
    const start = this.ctx.currentTime+delay
    const source = this.ctx.createBufferSource()
    source.buffer = this.noise
    const filter = this.ctx.createBiquadFilter()
    filter.type = 'bandpass'
    filter.frequency.value = freq
    filter.Q.value = 2
    source.connect(filter)
    this.envelope(filter,start,level,length)
    source.start(start,Math.random()*4,length)
  }

  pour() {
    for (let i=0;i<24;i++) this.tap(420+Math.random()*1100,.14,.22,i*.048)
  }
}
