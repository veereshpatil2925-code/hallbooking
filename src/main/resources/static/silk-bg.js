/* =========================================================
   SILK BACKGROUND (fast version)
   The graphics chip paints flowing silk ONCE when the page opens (a different pattern on every visit),
   then it stays as a still image.
   Nothing keeps redrawing, so the page stays smooth.
   ========================================================= */
(function () {
    if (window.__pmSilk) return;
    window.__pmSilk = true;

    const layer = document.createElement('div');
    layer.className = 'pm-silk';
    layer.setAttribute('aria-hidden', 'true');

    const W = Math.min(1280, Math.round(innerWidth * .6)), H = Math.min(900, Math.round(innerHeight * .6));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(64, W); canvas.height = Math.max(64, H);
    const gl = canvas.getContext('webgl', { antialias: false, preserveDrawingBuffer: true, powerPreference: 'low-power' });
    if (!gl) return;

    const vert = 'attribute vec2 p;void main(){gl_Position=vec4(p,0.,1.);}';
    const frag = `
precision mediump float;
uniform vec2 res; uniform float seed;
float h(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float n(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);
  return mix(mix(h(i),h(i+vec2(1,0)),f.x),mix(h(i+vec2(0,1)),h(i+vec2(1,1)),f.x),f.y);}
float fbm(vec2 p){float v=0.,a=.5;for(int i=0;i<5;i++){v+=a*n(p);p*=2.02;a*=.5;}return v;}
void main(){
  vec2 p=gl_FragCoord.xy/res; p.x*=res.x/res.y; p+=seed;
  vec2 q=vec2(fbm(p*1.3),fbm(p*1.3+vec2(5.2,1.3)));
  vec2 r=vec2(fbm(p*1.3+3.5*q+vec2(1.7,9.2)),fbm(p*1.3+3.5*q+vec2(8.3,2.8)));
  float f=fbm(p*1.3+3.*r);
  vec3 paper=vec3(.969,.957,.984), pink=vec3(.96,.74,.83), gold=vec3(1.,.84,.58), mint=vec3(.78,.92,.85), lilac=vec3(.84,.79,.96);
  vec3 c=mix(paper,pink,smoothstep(.25,.85,f));
  c=mix(c,gold,smoothstep(.35,.95,length(q))*.55);
  c=mix(c,mint,smoothstep(.55,1.,r.y)*.45);
  c=mix(c,lilac,smoothstep(.5,.95,q.x)*.35);
  float silk=pow(abs(sin(f*11.+r.x*4.)),24.);
  c+=silk*.18*vec3(1.,.95,.85);
  c=mix(paper,c,.8);
  gl_FragColor=vec4(c,1.);
}`;
    const sh = (t, s) => { const x = gl.createShader(t); gl.shaderSource(x, s); gl.compileShader(x); return gl.getShaderParameter(x, gl.COMPILE_STATUS) ? x : null; };
    const vs = sh(gl.VERTEX_SHADER, vert), fs = sh(gl.FRAGMENT_SHADER, frag);
    if (!vs || !fs) return;
    const pr = gl.createProgram(); gl.attachShader(pr, vs); gl.attachShader(pr, fs); gl.linkProgram(pr);
    if (!gl.getProgramParameter(pr, gl.LINK_STATUS)) return;
    gl.useProgram(pr);
    const buf = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
    const loc = gl.getAttribLocation(pr, 'p'); gl.enableVertexAttribArray(loc); gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
    gl.viewport(0, 0, canvas.width, canvas.height);
    gl.uniform2f(gl.getUniformLocation(pr, 'res'), canvas.width, canvas.height);
    gl.uniform1f(gl.getUniformLocation(pr, 'seed'), Math.random() * 40);
    gl.drawArrays(gl.TRIANGLES, 0, 3);

    canvas.toBlob(blob => {
        if (!blob) return;
        layer.style.backgroundImage = `url(${URL.createObjectURL(blob)})`;
        document.body.prepend(layer);
        requestAnimationFrame(() => layer.classList.add('on'));
        const ext = gl.getExtension('WEBGL_lose_context'); if (ext) ext.loseContext();   // free the graphics chip
    }, 'image/jpeg', .9);

})();
