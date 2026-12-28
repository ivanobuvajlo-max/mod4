"""Генерирует post_effect для всех положений ползунков Bloom: радиус, сила, порог."""
import json, os

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/armorhud/post_effect')
QUAD = 'armorhud:post/bloom'


def inp(name, target):
    return {'sampler_name': name, 'target': target, 'bilinear': True}


def step(frag, inputs, output, block, name, kind, value):
    return {'vertex_shader': QUAD, 'fragment_shader': frag, 'inputs': inputs, 'output': output,
            'uniforms': {block: [{'name': name, 'type': kind, 'value': value}]}}


for r in range(1, 6):
    for i in range(1, 6):
        for t, threshold in enumerate((0.60, 0.68, 0.76, 0.84, 0.90), 1):
            k = 0.2 + 0.8 * r
            passes = [step('armorhud:post/bloom_extract', [inp('In', 'minecraft:main')], 'a',
                           'ExtractConfig', 'Threshold', 'float', threshold)]
            for scale in (0.5, 1.0, 1.6):
                d = round(k * scale, 3)
                for src, dst, vec in (('a', 'b', [d, 0.0]), ('b', 'a', [0.0, d])):
                    passes.append(step('armorhud:post/bloom_blur', [inp('In', src)], dst,
                                       'BlurConfig', 'Step', 'vec2', vec))
            passes.append(step('armorhud:post/bloom_mix', [inp('In', 'minecraft:main'), inp('Bloom', 'a')], 'b',
                               'MixConfig', 'Intensity', 'float', round(0.05 + 0.3 * i, 2)))
            passes.append(step('minecraft:post/blit', [inp('In', 'b')], 'minecraft:main',
                               'BlitConfig', 'ColorModulate', 'vec4', [1.0, 1.0, 1.0, 1.0]))
            with open(os.path.join(OUT, f'bloom_{r}_{i}_{t}.json'), 'w') as f:
                json.dump({'targets': {'a': {}, 'b': {}}, 'passes': passes}, f, indent=1)
