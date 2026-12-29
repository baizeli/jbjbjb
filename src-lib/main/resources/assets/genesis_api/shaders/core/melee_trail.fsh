#version 150

#define M_PI 3.1415926535897932384626433832795

const int cosmiCcount = 10;
const int cosmiCoutof = 101;

uniform sampler2D Sampler0;
uniform sampler2D Texture0;
uniform sampler2D Texture1;
uniform sampler2D Texture2;
uniform sampler2D WarpTexture0;
uniform sampler2D ColorTexture0;
uniform sampler2D MainTarget0;
uniform sampler2D BloomTexture0;
uniform sampler2D StarTexture0;

uniform float time;
uniform vec2 screenSize;
uniform int useType;
uniform int warpType;   // ★ 扭曲 pass(useType==-1)用:告诉着色器按哪种类型的算法算扭曲偏移
uniform float speed;
uniform float brightness;
uniform mat2 starUV[cosmiCcount];
uniform float yaw;
uniform float pitch;
uniform float cosmicScale;

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 fPos;

out vec4 fragColor;

vec3 enhanceContrast(vec3 color, float contrast)
{
    return clamp((color - 0.5) * contrast + 0.5, 0.0, 1.0);
}

mat4 rotationMatrix(vec3 axis, float angle)
{
    axis = normalize(axis);
    float s = sin(angle);
    float c = cos(angle);
    float oc = 1.0 - c;

    return mat4(
    oc * axis.x * axis.x + c,           oc * axis.x * axis.y - axis.z * s,  oc * axis.z * axis.x + axis.y * s,  0.0,
    oc * axis.x * axis.y + axis.z * s,  oc * axis.y * axis.y + c,           oc * axis.y * axis.z - axis.x * s,  0.0,
    oc * axis.z * axis.x - axis.y * s,  oc * axis.y * axis.z + axis.x * s,  oc * axis.z * axis.z + c,           0.0,
    0.0,                                 0.0,                                 0.0,                                 1.0
    );
}

vec4 renderCosmic(float cosmicTime)
{
    int uvtiles = 16;

    vec4 col = vec4(0.1, 0.0, 0.0, 1.0);

    float pulse = mod(cosmicTime, 400.0) / 400.0;
    col.g = sin(pulse * M_PI * 2.0) * 0.075 + 0.225;
    col.b = cos(pulse * M_PI * 2.0) * 0.05 + 0.3;

    vec4 dir = normalize(vec4(-fPos, 0.0));

    float sb = sin(pitch);
    float cb = cos(pitch);
    dir = normalize(vec4(dir.x, dir.y * cb - dir.z * sb, dir.y * sb + dir.z * cb, 0.0));

    float sa = sin(-yaw);
    float ca = cos(-yaw);
    dir = normalize(vec4(dir.z * sa + dir.x * ca, dir.y, dir.z * ca - dir.x * sa, 0.0));

    vec4 ray;

    for (int i = 0; i < 16; i++)
    {
        int mult = 16 - i;

        int j = i + 7;
        float rand1 = (j * j * 4321 + j * 8) * 2.0;
        int k = j + 1;
        float rand2 = (k * k * k * 239 + k * 37) * 3.6;
        float rand3 = rand1 * 347.4 + rand2 * 63.4;

        vec3 axis = normalize(vec3(sin(rand1), sin(rand2), cos(rand3)));
        ray = dir * rotationMatrix(axis, mod(rand3, 2.0 * M_PI));

        float rawu = 0.5 + (atan(ray.z, ray.x) / (2.0 * M_PI));
        float rawv = 0.5 + (asin(ray.y) / M_PI);

        float scale = mult * 0.5 + 2.75 * cosmicScale;
        float u = rawu * scale;
        float v = (rawv + cosmicTime * 0.0002 * (1.0 / cosmicScale)) * scale * 0.6 * cosmicScale;

        vec2 tex = vec2(u, v);

        int tu = int(mod(floor(u * uvtiles), uvtiles));
        int tv = int(mod(floor(v * uvtiles), uvtiles));

        int position = ((171 * tu) + (489 * tv) + (303 * (i + 31)) + 179);
        int symbol = int(mod(position, cosmiCoutof));
        int rotation = int(mod(pow(float(tu), float(tv)) + tu + 3 + tv * i, 8));
        bool flip = false;
        if (rotation >= 4)
        {
            rotation -= 4;
            flip = true;
        }

        if (symbol >= 0 && symbol < cosmiCcount)
        {
            float ru = clamp(mod(u, 1.0) * uvtiles - tu, 0.0, 1.0);
            float rv = clamp(mod(v, 1.0) * uvtiles - tv, 0.0, 1.0);

            if (flip)
            {
                ru = 1.0 - ru;
            }

            float oru = ru;
            float orv = rv;

            if (rotation == 1)
            {
                oru = 1.0 - rv;
                orv = ru;
            }
            else if (rotation == 2)
            {
                oru = 1.0 - ru;
                orv = 1.0 - rv;
            }
            else if (rotation == 3)
            {
                oru = rv;
                orv = 1.0 - ru;
            }

            float umin = starUV[symbol][0][0];
            float umax = starUV[symbol][1][0];
            float vmin = starUV[symbol][0][1];
            float vmax = starUV[symbol][1][1];

            vec2 cosmictex;
            cosmictex.x = umin * (1.0 - oru) + umax * oru;
            cosmictex.y = vmin * (1.0 - orv) + vmax * orv;

            vec4 tcol = texture(StarTexture0, cosmictex);

            float a = tcol.r * (0.5 + (1.0 / mult) * 1.0) * (1.0 - smoothstep(0.15, 0.48, abs(rawv - 0.5)));

            float r = (mod(rand1, 29.0) / 29.0) * 0.3 + 0.4;
            float g = (mod(rand2, 35.0) / 35.0) * 0.4 + 0.6;
            float b = (mod(rand1, 17.0) / 17.0) * 0.3 + 0.7;

            col = col + vec4(r, g, b, 1.0) * a;
        }
    }

    col = clamp(col, 0.0, 1.0);
    return col;
}

// =====================================================================
// ★ 扭曲 pass(useType == -1):只输出被扭曲后的主缓冲,不掺任何刀光颜色。
//   warpType = 实体原本的 useType,决定用哪种偏移算法。
//   所有 fragment 都输出 alpha=1 → 全替换;没扭曲的地方 warpOffset≈0,
//   采样到的就是原像素本身 → 看不出任何变化(行为与原版一致)。
// =====================================================================
vec4 renderWarpPass()
{
    vec2 screenUV = gl_FragCoord.xy / screenSize;
    vec2 warpOffset = vec2(0.0);

    if (warpType == 2 || warpType == 3)
    {
        vec4 warpTex = texture(WarpTexture0, texCoord0);
        float warpStrength = dot(warpTex.rgb, vec3(0.299, 0.587, 0.114));
        warpOffset = (texCoord0 - 0.5) * warpStrength * 0.1;
    }
    else if (warpType == 4 || warpType == 5)
    {
        vec4 baseTex = texture(Sampler0, texCoord0);
        float baseLuma = dot(baseTex.rgb, vec3(0.299, 0.587, 0.114));
        float mask = baseLuma * baseTex.a;
        mask = pow(mask, 1.5);
        mask = smoothstep(0.02, 0.6, mask);
        float warpAmount = mask * 0.015;
        warpOffset = (texCoord0 - vec2(0.5)) * warpAmount;
    }

    vec2 warpedUV = screenUV + warpOffset;
    vec3 background = texture(MainTarget0, warpedUV).rgb;
    return vec4(background, 1.0);
}

void main()
{
    // ★ 扭曲层:走独立路径,直接返回,完全不参与下方的颜色/自发光计算
    if (useType == -1)
    {
        fragColor = renderWarpPass();
        return;
    }

    vec2 sampleUV = texCoord0;

    if (useType == 2 || useType == 3)
    {
        // 注意:这是「基础纹理 UV 扭曲」,属于刀光自身外观,不是屏幕折射,保留在颜色 pass
        vec4 warpTex = texture(WarpTexture0, texCoord0);
        float warpStrength = dot(warpTex.rgb, vec3(0.299, 0.587, 0.114));
        vec2 offset = (texCoord0 - 0.5) * warpStrength * 0.1;
        sampleUV = texCoord0 + offset;
    }

    vec4 baseTex = texture(Sampler0, sampleUV);

    float baseLuma = dot(baseTex.rgb, vec3(0.299, 0.587, 0.114));
    float baseAlphaMask = baseLuma * baseTex.a;

    vec4 texColor = baseTex;
    texColor.rgb *= brightness;

    if (useType == 1)
    {
        vec2 animatedUV = vec2(texCoord0.x + time * speed, texCoord0.y);
        vec4 texture0Color = texture(Texture0, fract(animatedUV));

        float tex0Luma = dot(texture0Color.rgb, vec3(0.299, 0.587, 0.114));
        float tex0Mask = tex0Luma * texture0Color.a;

        texColor.rgb *= texture0Color.rgb;
        baseAlphaMask *= tex0Mask;
    }

    if (useType == 2)
    {
        vec2 animatedUV = vec2(texCoord0.x + time * speed, texCoord0.y);
        vec4 texture0Color = texture(Texture0, fract(animatedUV));

        float tex0Luma = dot(texture0Color.rgb, vec3(0.299, 0.587, 0.114));
        float tex0Mask = tex0Luma * texture0Color.a;

        float contrastStrength = 2.0;
        texture0Color.rgb = enhanceContrast(texture0Color.rgb, contrastStrength);

        float brightnessBoost = 1.75;
        texture0Color.rgb *= brightnessBoost;

        texColor.rgb *= texture0Color.rgb;
        baseAlphaMask *= tex0Mask;
    }

    if (useType == 3)
    {
        float mask = pow(baseLuma * baseTex.a, 2.0);
        mask = smoothstep(0.0, 0.8, mask);

        vec2 tex1Size = vec2(textureSize(Texture1, 0));
        vec2 tex2Size = vec2(textureSize(Texture2, 0));
        vec2 screenPixel = gl_FragCoord.xy;

        float tileScale = 1.0;

        vec2 tileUV1 = screenPixel / tex1Size * tileScale;
        vec2 tileUV2 = screenPixel / tex2Size * tileScale;

        float speed1 = speed * 0.8;
        tileUV1.x += time * speed1;

        float speed2 = speed * 0.6;
        tileUV2.x -= time * speed2;
        tileUV2.y -= time * speed2 * 0.7;

        vec3 tex1Color = texture(Texture1, fract(tileUV1)).rgb;
        vec3 tex2Color = texture(Texture2, fract(tileUV2)).rgb;

        vec3 mulResult = tex1Color * tex2Color;
        mulResult *= 3.0;
        mulResult = enhanceContrast(mulResult, 2.2);

        vec3 addResult = tex1Color + tex2Color;
        vec3 combined = mix(mulResult, addResult, 0.15);

        combined *= brightness;
        combined *= 1.5;

        texColor.rgb = combined;
        texColor.a = mask;
        baseAlphaMask = mask;
    }

    if (useType == 4)
    {
        float mask = baseLuma * baseTex.a;
        mask = pow(mask, 1.5);
        mask = smoothstep(0.02, 0.6, mask);

        vec4 cosmicColor = renderCosmic(time * 4);

        cosmicColor.rgb *= brightness;
        cosmicColor.rgb *= 1.5;

        texColor.rgb = cosmicColor.rgb;
        texColor.a = mask;
        baseAlphaMask = mask;
    }

    if (useType == 5)
    {
        float mask = baseLuma * baseTex.a;
        mask = pow(mask, 1.5);
        mask = smoothstep(0.02, 0.6, mask);

        // 渲染星空（和类型4完全一样）
        vec4 cosmicColor = renderCosmic(time * 4);

        cosmicColor.rgb *= brightness;
        cosmicColor.rgb *= 1.5;

        float cosmicLuma = dot(cosmicColor.rgb, vec3(0.299, 0.587, 0.114));
        // clamp 到 [0,1] 范围作为色条采样坐标
        float rampU = clamp(cosmicLuma, 0.0, 1.0);
        vec4 rampColor = texture(ColorTexture0, vec2(rampU, 0.5));

        texColor.rgb = rampColor.rgb * cosmicLuma * 2.0;

        texColor.a = mask;
        baseAlphaMask = mask;
    }

    if (useType != 3 && useType != 4 && useType != 5)
    {

    }
    vec4 bloomColor = texture(BloomTexture0, texCoord0);
    float bloomMask = smoothstep(0.0, 0.3, baseAlphaMask);
    texColor.rgb += bloomColor.rgb * brightness * bloomMask;

    float finalAlpha;

    if (useType == 3 || useType == 4 || useType == 5)
    {
        finalAlpha = baseAlphaMask * vertexColor.a;
    }
    else
    {
        float finalLuma = dot(texColor.rgb, vec3(0.299, 0.587, 0.114));
        float lumaMask = smoothstep(0.0, 0.15, finalLuma);
        finalAlpha = lumaMask * baseAlphaMask * vertexColor.a;
    }

    vec4 finalColor;

    if (useType == 3 || useType == 4 || useType == 5)
    {
        finalColor = vec4(texColor.rgb, finalAlpha);
    }
    else
    {
        finalColor = vec4(texColor.rgb * vertexColor.rgb, finalAlpha);
    }

    if (textureSize(ColorTexture0, 0).x > 1)
    {
        float angle45 = radians(45.0);
        float adjustedY = texCoord0.y * cos(angle45) + texCoord0.x * sin(angle45);
        vec4 colorRamp = texture(ColorTexture0, vec2(adjustedY, 0.0));
        if (useType != 3 && useType != 4 && useType != 5)
        {
            finalColor.rgb *= colorRamp.rgb;
            finalColor.a *= colorRamp.a;
        }
    }

    // ★ 原来这里的「屏幕空间扭曲块」已整体移到 useType==-1 的扭曲 pass,这里不再做任何折射。
    //   颜色 pass 现在只输出正常 alpha 混合的刀光,可以被 Bloom 正常发光。

    fragColor = finalColor;
}
