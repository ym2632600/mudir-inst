# توقيع الأوامر (HMAC-SHA256)

التطبيق بيقدر يتحقق إن الأمر جاي من حد عارف السر، مش بس من حد عنده صلاحية كتابة على القناة.
السر بيتولد على الجهاز (256 بت) وبيظهر في: الإعدادات ← توقيع الأوامر ← نسخ.

## النص اللي بيتوقّع

```
id + "|" + type + "|" + canon(params)
```

- `id`: معرّف الأمر زي ما هو في القناة.
- `type`: نوع الأمر.
- `canon(params)`: الوسيطات بشكل قانوني:
  - الكائن: `{k1=v1,k2=v2}` والمفاتيح مرتبة أبجديًا (ترتيب بايتي تصاعدي).
  - المصفوفة: `[v1,v2]` بترتيبها الأصلي.
  - النص: زي ما هو من غير علامات تنصيص.
  - الرقم والقيمة المنطقية: تمثيلهم النصي المعتاد (`1`، `true`).
  - القيمة الفاضية: `null`.
  - مفيش مسافات في أي مكان.

## التوقيع

`hex(HMAC-SHA256(key = سر الجهاز كبايتات، message = النص اللي فوق بـUTF-8))`

النتيجة نص hex صغير (lowercase) في الحقل `sig` جوه الأمر.

## مثال مرجعي (اختبر بيه تطبيقك)

```
key (hex)      = 0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20
id             = cmd-1
type           = ui_plan
params         = {"app":"com.whatsapp","steps":["a","b"],"opts":{"y":"2","x":"1"}}
canonical text = cmd-1|ui_plan|{app=com.whatsapp,opts={x=1,y=2},steps=[a,b]}
sig (hex)      = aa49c7b808f99bcd6d4e847fbfa2534726d41426215b015d522892b5fb034b18
```

## كود مرجعي

```python
import hmac, hashlib

def canon(o):
    if o is None:
        return "null"
    if isinstance(o, dict):
        return "{" + ",".join(f"{k}={canon(o[k])}" for k in sorted(o)) + "}"
    if isinstance(o, list):
        return "[" + ",".join(canon(v) for v in o) + "]"
    if isinstance(o, bool):
        return "true" if o else "false"
    return str(o)

def sign(secret_hex, cmd_id, ctype, params):
    text = f"{cmd_id}|{ctype}|{canon(params)}"
    return hmac.new(bytes.fromhex(secret_hex), text.encode("utf-8"), hashlib.sha256).hexdigest()
```

## أوضاع التحقق في التطبيق

| الوضع | الأمر من غير `sig` | الأمر بـ`sig` |
| --- | --- | --- |
| مقفول | مقبول | مقبول (من غير تحقق) |
| تحقق لو موجود | مقبول | لازم يطابق |
| إلزامي | مرفوض | لازم يطابق |

أي رفض بيتسجل في سجل التدقيق بالسبب: `signature_required` أو `signature_mismatch`.
