# Weekly log (Neeraj Mandru)

This log was written up from my notes after the work was done, so the week dates are approximate. The code was uploaded to GitHub in stages on 7 December 2026, one commit per stage.

| Week (approx.) | Activities | Outcome |
|---|---|---|
| 1 (w/c 12 Oct) | Studied Llama 3.2, ExecuTorch and quantisation; set up WSL2 Ubuntu, Python 3.10 environment, cloned ExecuTorch; downloaded the Llama 3.2 1B Instruct checkpoint | Environment ready |
| 2 (w/c 19 Oct) | Installed ExecuTorch; solved "No module named executorch", the pytorch_tokenizers cmake error and the failed wheel build | Causes found: compiler version and memory |
| 3 (w/c 26 Oct) | Used gcc-14, raised WSL memory and swap; exported with 8da4w, KV cache, SDPA, XNNPACK and 4-bit embedding | .pte program (about 822 MB) |
| 4 (w/c 2 Nov) | Installed NDK r29, cross-compiled llama_main for arm64, enabled USB debugging, pushed files with adb | About 39 tokens/s, 2.5 s load, 1.1 GB RSS |
| 5 (w/c 9 Nov) | Created the Android app and the on-device Llama chat with the ExecuTorch Android library | Chat runs on the phone |
| 6 (w/c 16 Nov) | Added barcode scanning, food databases, photo recognition and results screens; wrote and ran the computer-vision notebook | Food results from barcode, search and photo |
| 7 (w/c 23 Nov) | Added food comparison, PDF report, languages and icons | Features complete |
| 8 (w/c 30 Nov) | Added Firebase sign-in (e-mail, Google, Microsoft, GitHub), a redesigned scanner and gallery picker; rebuilt the AI layer after provider errors; fixed non-food barcodes and added result labels; wrote the report | App stable on the test phone |

Mapping of commits to weeks: commit 1 = weeks 1-4 (documentation), commit 2 = week 5, commit 3 = weeks 6-7, commit 4 = week 8.
