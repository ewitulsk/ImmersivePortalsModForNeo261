#version 330

#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

out vec4 fragColor;

void main() {
    vec2 textureSizePx = vec2(textureSize(Sampler0, 0));
    vec2 screenUv = gl_FragCoord.xy / textureSizePx;
    fragColor = texture(Sampler0, screenUv) * ColorModulator;
}
