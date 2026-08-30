import os
import re

# Define a pasta raiz
pasta_raiz = '.'  # Substitua pelo caminho da sua pasta

# Regex para encontrar o tempo na linha
tempo_regex = re.compile(r'command took .*?(\d+):(\d+):(\d+\.\d+)')

# Lista para armazenar os tempos
tempos = []

# Percorre todos os arquivos e subpastas da pasta raiz
for subdir, _, files in os.walk(pasta_raiz):
    for file in files:
        if file == 'sim.txt':
            caminho_arquivo = os.path.join(subdir, file)
            with open(caminho_arquivo, 'r') as f:
                linhas = f.readlines()
                if linhas:
                    ultima_linha = linhas[-1].strip()
                    # Verifica se a última linha contém o padrão esperado
                    match = tempo_regex.search(ultima_linha)
                    if match:
                        horas = int(match.group(1))
                        minutos = int(match.group(2))
                        segundos = float(match.group(3))
                        # Converte o tempo total para milissegundos
                        tempo_ms = (horas * 3600 + minutos * 60 + segundos) * 1000
                        tempos.append(f"{caminho_arquivo}: {tempo_ms:.2f} ms")

# Escreve os tempos em time.txt
with open(os.path.join(pasta_raiz, 'time.txt'), 'w') as f:
    for tempo in tempos:
        f.write(f"{tempo}\n")

print("Tempos extraídos e salvos em time.txt.")
