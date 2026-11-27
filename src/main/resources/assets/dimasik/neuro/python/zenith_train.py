import argparse
import base64
import bisect
import json
import math
import os
import struct
import sys
import torch
from torch import nn
import torch.nn.functional as F

torch.set_num_threads(min(4, os.cpu_count() or 1))

def read_tensor(entry):
    raw = base64.b64decode(entry['b64'], validate=True)
    count = math.prod(entry['shape'])
    if len(raw) != count * 4:
        raise ValueError('Incorrect weight length')
    return torch.tensor(struct.unpack('<%sf' % count, raw), dtype=torch.float32).reshape(entry['shape'])

def write_tensor(entry, tensor):
    values = tensor.detach().cpu().contiguous().reshape(-1).tolist()
    if not all(math.isfinite(x) for x in values):
        raise ValueError('Non-finite trained weights')
    entry['b64'] = base64.b64encode(struct.pack('<%sf' % len(values), *values)).decode('ascii')

class Camera(nn.Module):
    def __init__(self, model):
        super().__init__()
        w = model['weights']
        self.h = model['h']
        self.pemb = nn.Parameter(read_tensor(w['pemb0']))
        self.inp = nn.Linear(*reversed(w['inp.0.weight']['shape']))
        self.rnn = nn.GRU(self.h, self.h, model['layers'], batch_first=True)
        self.yaw0 = nn.Linear(*reversed(w['yaw.0.weight']['shape']))
        self.yaw2 = nn.Linear(*reversed(w['yaw.2.weight']['shape']))
        self.yemb = nn.Embedding(*w['yemb.weight']['shape'])
        self.pitch0 = nn.Linear(*reversed(w['pitch.0.weight']['shape']))
        self.pitch2 = nn.Linear(*reversed(w['pitch.2.weight']['shape']))
        with torch.no_grad():
            for module, prefix in ((self.inp,'inp.0'), (self.yaw0,'yaw.0'), (self.yaw2,'yaw.2'),
                                   (self.pitch0,'pitch.0'), (self.pitch2,'pitch.2')):
                module.weight.copy_(read_tensor(w[prefix+'.weight']))
                module.bias.copy_(read_tensor(w[prefix+'.bias']))
            self.yemb.weight.copy_(read_tensor(w['yemb.weight']))
            for name, value in self.rnn.named_parameters():
                value.copy_(read_tensor(w['rnn.'+name]))

    def encode(self, x, state=None):
        p = self.pemb.expand(*x.shape[:-1], -1)
        x = F.gelu(self.inp(torch.cat((x, p), dim=-1)))
        return self.rnn(x, state)

    def heads(self, hidden, yaw_class):
        yaw = self.yaw2(F.gelu(self.yaw0(hidden)))
        pitch = self.pitch2(F.gelu(self.pitch0(torch.cat((hidden, self.yemb(yaw_class)), dim=-1))))
        return yaw, pitch

def classify(value, edges, bins):
    if abs(value) < 1.0e-6:
        return 0
    index = max(0, min(bins-1, bisect.bisect_right(edges, abs(value))-1))
    return index + 1 + (bins if value < 0 else 0)

def input_for_ref(model, features, keys):
    x = list(features)
    for index in model.get('drop', []):
        x[index] = 0.0
    if model.get('keys_now'):
        x.extend((keys >> i) & 1 for i in range(7))
    if model.get('intent'):
        x.append(model['intent_hold']['ref'] if features[21] > .5 else 0.0)
    return x

def update_reference(model, net):
    net.eval()
    with torch.no_grad():
        for row in model['ref']:
            start = row['start']
            inputs = [input_for_ref(model, row['G'][i-1] if i else [0.0]*model['nf'], int(row['rec']['keys'][i]))
                      for i in range(start, len(row['G']))]
            hidden, _ = net.encode(torch.tensor([inputs], dtype=torch.float32))
            y = torch.tensor([row['yc']], dtype=torch.long)
            ly, lp = net.heads(hidden, y)
            row['ly'], row['lp'] = ly[0].tolist(), lp[0].tolist()

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--base', required=True)
    parser.add_argument('--samples', required=True)
    parser.add_argument('--output', required=True)
    args = parser.parse_args()
    with open(args.base, encoding='utf-8') as f:
        model = json.load(f)
    if model.get('format') != 'neurotest-bc-camera-v1' or model.get('guide') or model.get('limits'):
        raise ValueError('Unsupported Zenith model architecture')
    sequences = []
    current = []
    with open(args.samples, encoding='utf-8') as f:
        for line in f:
            row = json.loads(line)
            x = row['x']
            if len(x) != model['nf'] + int(bool(model.get('intent'))) + 7*int(bool(model.get('keys_now'))) or not all(math.isfinite(v) for v in x):
                raise ValueError('Invalid sample input')
            if row['start'] and current:
                sequences.append(current)
                current = []
            current.append((x, classify(row['yaw'], model['edges'], model['nb']), classify(row['pitch'], model['edges'], model['nb'])))
    if current:
        sequences.append(current)
    sequences = [s for s in sequences if len(s) >= 8]
    total_samples = sum(map(len, sequences))
    if total_samples < 1000:
        raise ValueError('At least 1000 samples in sequences of 8 ticks are required')
    moving = sum(1 for sequence in sequences for _, yaw, pitch in sequence if yaw != 0 or pitch != 0)
    if moving < max(25, int(total_samples * 0.05)):
        raise ValueError('Too few manual camera movements; record more active fights')
    net = Camera(model)
    for parameter in net.parameters():
        parameter.requires_grad_(False)
    for layer in (net.yaw0, net.yaw2, net.pitch0, net.pitch2, net.yemb):
        for parameter in layer.parameters():
            parameter.requires_grad_(True)
    if len(sequences) == 1:
        seq = sequences[0]
        cut = int(len(seq)*0.8)
        train_sequences, validation_sequences = [seq[:cut]], [seq[min(len(seq), cut+48):]]
    else:
        nval = max(1, len(sequences)//5)
        train_sequences, validation_sequences = sequences[:-nval], sequences[-nval:]
    if sum(map(len, train_sequences)) < 100 or sum(map(len, validation_sequences)) < 8:
        raise ValueError('Insufficient separate training and validation sequences')

    def encode_sequences(source):
        encoded, labels_y, labels_p = [], [], []
        with torch.no_grad():
            for seq in source:
                state = None
                for offset in range(0, len(seq), 256):
                    chunk = seq[offset:offset+256]
                    hidden, state = net.encode(torch.tensor([[r[0] for r in chunk]], dtype=torch.float32), state)
                    encoded.append(hidden[0].detach())
                    labels_y.extend(r[1] for r in chunk)
                    labels_p.extend(r[2] for r in chunk)
        return torch.cat(encoded), torch.tensor(labels_y), torch.tensor(labels_p)

    h, y, p = encode_sequences(train_sequences)
    vh, vy, vp = encode_sequences(validation_sequences)
    def validation_loss():
        with torch.no_grad():
            ly, lp = net.heads(vh, vy)
            return (F.cross_entropy(ly, vy) + F.cross_entropy(lp, vp)).item()
    baseline = best = validation_loss()
    best_state = None
    optimizer = torch.optim.AdamW([v for v in net.parameters() if v.requires_grad], lr=0.0001, weight_decay=0.01)
    generator = torch.Generator().manual_seed(1009)
    for epoch in range(6):
        order = torch.randperm(len(y), generator=generator)
        total = 0.0
        for ids in order.split(128):
            ly, lp = net.heads(h[ids], y[ids])
            loss = F.cross_entropy(ly, y[ids]) + F.cross_entropy(lp, p[ids])
            optimizer.zero_grad()
            loss.backward()
            nn.utils.clip_grad_norm_([v for v in net.parameters() if v.requires_grad], 1.0)
            optimizer.step()
            total += loss.item() * len(ids)
        score = validation_loss()
        if math.isfinite(score) and score < best - 1.0e-5:
            best = score
            best_state = {key: value.detach().clone() for key, value in net.state_dict().items()}
        print('NEURO epoch %d/6 loss %.4f validation %.4f (base %.4f)' % (epoch+1, total/len(y), score, baseline), flush=True)
    if best_state is None:
        raise ValueError('Validation did not improve; collect more varied manual samples')
    net.load_state_dict(best_state)
    weights = model['weights']
    for layer, prefix in ((net.yaw0,'yaw.0'), (net.yaw2,'yaw.2'), (net.pitch0,'pitch.0'), (net.pitch2,'pitch.2')):
        write_tensor(weights[prefix+'.weight'], layer.weight)
        write_tensor(weights[prefix+'.bias'], layer.bias)
    write_tensor(weights['yemb.weight'], net.yemb.weight)
    model['source'] = 'skadi-zenith-v2-personal'
    update_reference(model, net)
    with open(args.output, 'w', encoding='utf-8') as f:
        json.dump(model, f, separators=(',', ':'), allow_nan=False)
    print('NEURO saved and ready for Java verification', flush=True)

if __name__ == '__main__':
    try:
        main()
    except Exception as exc:
        print('NEURO error: ' + str(exc), flush=True)
        sys.exit(1)
