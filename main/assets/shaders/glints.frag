#define HIGHP

#define NSCALE 1100.0
#define SPEED 0.05

uniform sampler2D u_noise;

uniform vec2 u_campos;
uniform vec2 u_resolution;
uniform float u_time;
uniform vec4 u_color;

varying vec2 v_texCoords;

void main(){
    vec2 coords = (v_texCoords * u_resolution + u_campos) / NSCALE;

    float btime = u_time * SPEED / NSCALE;
    vec4 noise1 = texture2D(u_noise, coords + vec2(btime) * vec2(-0.9, 0.8));
    vec4 noise2 = texture2D(u_noise, coords + vec2(btime * 1.1) * vec2(0.8, -1.0));

    gl_FragColor = vec4(u_color.rgb, min(noise1.a, noise2.a) * u_color.a);
}
