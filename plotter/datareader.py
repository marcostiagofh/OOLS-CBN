import dataclasses as dc
import pandas as pd
import numpy as np
from pathlib import Path
import re

@dc.dataclass(init=True)
class DataReader:
    dataset: str = dc.field(init=True)
    project: str = dc.field(init=True)
    num_nodes: int = dc.field(init=True)
    switch_size: int = dc.field(init=True)
    num_sims: int = dc.field(init=True)
    mu: int = dc.field(init=True, default=None)
    switch_ports: int = dc.field(init=False)
    num_switches_1: int = dc.field(init=False)
    num_switches_2: int = dc.field(init=False)
    max_rounds: int = dc.field(init=False)

    def __post_init__ (self) -> None:
        self.max_rounds = -1
        #print(self.file_path)
        for sim_id in range(1, self.num_sims + 1):
            with open(self.file_path / f"{sim_id}/simulation_info.txt") as sim_file:
                self.max_rounds = max(
                    self.max_rounds, int(sim_file.readline().split(",")[1])
                )
        #print(self.max_rounds)
        with open(self.file_path / f"{sim_id}/simulation_info.txt") as sim_file:
            sim_file.readline()

            _, clusters_1, _, c1_size = sim_file.readline().split(",")
            _, clusters_2, _, c2_size = sim_file.readline().split(",")
            clusters_1, c1_size, clusters_2, c2_size = map(
                int, (clusters_1, c1_size, clusters_2, c2_size)
            )

            self.num_switches_1 = clusters_1 * c1_size
            self.num_switches_2 = clusters_2 * c2_size

        self.switch_ports = self.switch_size // 2

    @property
    def num_switches (self) -> int:
        return self.num_switches_1 + self.num_switches_2

    @property
    def node_ports (self) -> int:
        return 4 * self.num_switches_1

    @property
    def file_path (self) -> Path:
        if self.project == "semiDisplayOpticNet":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-master/logs/output/{self.dataset}/{self.project}_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHLLFU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-LFU/logs/output/{self.dataset}/semiDisplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHLLRU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-LRU/logs/output/{self.dataset}/semiDisplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHL2H":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H/logs/output/{self.dataset}/semiDisplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHL2HLFU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H-LFU/logs/output/{self.dataset}/semiDisplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHL2HLRU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H-LRU/logs/output/{self.dataset}/semiDisplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "semiDisplayOpticNetHLAP":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-AP/logs/output/{self.dataset}/semiDisplayOpticNet_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "cbOptNet":
            return Path(
                Path(__file__).parent.parent /
                f"../CBOpticalNet-master/logs/output/{self.dataset}/{self.project}_{self.num_nodes}/{self.switch_size}/mirrored/{self.mu}/"
            )
        elif self.project == "cbOptNetHL":
            return Path(
                Path(__file__).parent.parent /
                f"../CBOpticalNet/logs/output/{self.dataset}/cbOptNet_{self.num_nodes}/{self.switch_size}/mirrored/{self.mu}/"
            )
        elif self.project == "cbOptNetHL2H":
            return Path(
                Path(__file__).parent.parent /
                f"../CBOpticalNet-2H/logs/output/{self.dataset}/cbOptNet_{self.num_nodes}/{self.switch_size}/mirrored/{self.mu}/"
            )
        elif self.project == "cbOptNetHL2HLFU":
            return Path(
                Path(__file__).parent.parent /
                f"../CBOpticalNet-2H-LFU/logs/output/{self.dataset}/cbOptNet_{self.num_nodes}/{self.switch_size}/mirrored/{self.mu}/"
            )
        elif self.project == "cbOptNetHL2HLRU":
            return Path(
                Path(__file__).parent.parent /
                f"../CBOpticalNet-2H-LRU/logs/output/{self.dataset}/cbOptNet_{self.num_nodes}/{self.switch_size}/mirrored/{self.mu}/"
            )
        elif self.project == "SplayOpticNet":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-master/logs/output/{self.dataset}/SplayOpticNet_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "SplayOpticNetHL2H":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H/logs/output/{self.dataset}/SplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "SplayOpticNetHL2HLFU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H-LFU/logs/output/{self.dataset}/SplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        elif self.project == "SplayOpticNetHL2HLRU":
            return Path(
                Path(__file__).parent.parent /
                f"../SemiDisplayOpticNet-2H-LRU/logs/output/{self.dataset}/SplayOpticNetHL_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )
        else:
            return Path(
                Path(__file__).parent.parent /
                f"logs/output/{self.dataset}/{self.project}_{self.num_nodes}/{self.switch_size}/{self.mu}/"
            )


    def cdf_active_switches (self) -> np.ndarray:
        cdf = np.zeros(self.num_switches, dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/routings.csv")
        alt_df = pd.read_csv(self.file_path / "1/alterations.csv")

        active_df = pd.concat(
            [rout_df[["round", "switch"]], alt_df[["round", "switch"]]]
        ).drop_duplicates().reset_index(drop=True)

        for _, row in active_df.iterrows():
            cdf[row["switch"]] += 1

        return cdf / self.max_rounds #10**3

    def cdf_active_ports (self) -> np.ndarray:
        cdf = np.zeros((self.num_switches, self.switch_ports), dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/routings.csv")
        alt_df = pd.read_csv(self.file_path / "1/alterations.csv").rename(
            columns={"node": "from_node"}
        )

        active_df = pd.concat(
            [rout_df[["switch", "from_node"]], alt_df[["switch", "from_node"]]]
        ).reset_index(drop=True)

        for _, row in active_df.iterrows():
            cdf[ row["switch"], row["from_node"] % self.switch_ports ] += 1

        return cdf.reshape(-1)

    def cdf_switch_active_ports (self) -> np.ndarray:
        cdf = np.zeros((self.num_switches, self.switch_ports), dtype=np.float64)
        #print(self.file_path / "1/routings.csv")
        rout_df = pd.read_csv(self.file_path / "1/routings.csv")
        #print(self.file_path / "1/alterations.csv")
        alt_df = pd.read_csv(self.file_path / "1/alterations.csv").rename(
            columns={"node": "from_node"}
        )

        active_df = pd.concat(
            [rout_df[["switch", "from_node"]], alt_df[["switch", "from_node"]]]
        ).drop_duplicates().reset_index(drop=True)

        for _, row in active_df.iterrows():
            cdf[ row["switch"], row["from_node"] % self.switch_ports ] = 1

        print(cdf)
        return np.sum(cdf, axis=1).T / self.switch_ports

    def cdf_node_routings (self) -> np.ndarray:
        cdf = np.zeros(self.num_nodes, dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/routings.csv")
        for _, row in rout_df.iterrows():
            cdf[row["from_node"]] += 1
            cdf[row["to_node"]] += 1

        return cdf / self.max_rounds

    def cdf_switch_routings (self) -> np.ndarray:
        cdf = np.zeros(self.num_switches, dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/routings.csv")
        for _, row in rout_df.iterrows():
            cdf[row["switch"]] += 1

        return cdf

    def cdf_node_alterations (self) -> np.ndarray:
        cdf = np.zeros(self.num_nodes, dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/alterations.csv")
        for _, row in rout_df.iterrows():
            cdf[row["node"]] += 1

        return cdf

    def cdf_switch_alterations (self) -> np.ndarray:
        cdf = np.zeros(self.num_switches, dtype=np.float64)

        rout_df = pd.read_csv(self.file_path / "1/alterations.csv")
        for _, row in rout_df.iterrows():
            cdf[row["switch"]] += 1

        return cdf

    def read_operations (self) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
        total_routing = np.empty(self.num_sims)
        total_alterations = np.empty(self.num_sims)
        
        for sim_id in range(1, self.num_sims + 1):
            file_df = pd.read_csv(self.file_path / f"{sim_id}/operations.csv")
            total_routing[sim_id - 1] = file_df.loc[file_df.name=="message-routing", "sum"].item()
            #print(self.file_path / f"{sim_id}/operations.csv")
            
            total_alterations[sim_id - 1] = int(file_df.loc[file_df.name=="link-alteration", "sum"].item())

        total_work = total_routing + total_alterations

        #print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return total_routing, total_alterations, total_work

    def read_operations_HL (self) -> tuple[np.ndarray, np.ndarray, np.ndarray, np.ndarray]:
        total_routing = np.empty(self.num_sims)
        total_alterations = np.empty(self.num_sims)
        total_heuristic_link = np.empty(self.num_sims)
        
        for sim_id in range(1, self.num_sims + 1):
            operations_path = self.file_path / f"{sim_id}/operations.csv"
            file_df = pd.read_csv(operations_path)

            total_routing[sim_id - 1] = file_df.loc[file_df.name=="message-routing", "sum"].item()
            #print(self.file_path / f"{sim_id}/operations.csv")
            
            link_alterations = float(file_df.loc[file_df.name=="link-alteration", "sum"].item())
            heuristic_link_creations = float(file_df.loc[file_df.name=="heuristic-link-creation", "sum"].item())

            # OOLS link creations are included in link-alteration and are split out
            # here so the stacked plots can show them as a separate component.
            if link_alterations < heuristic_link_creations:
                raise ValueError(
                    f"Inconsistent OOLS metrics in {operations_path}: "
                    "link-alteration must include heuristic-link-creation"
                )

            total_alterations[sim_id - 1] = link_alterations - heuristic_link_creations
            total_heuristic_link[sim_id - 1] = heuristic_link_creations
                        
        total_work = total_routing + total_alterations + total_heuristic_link       

        #print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return total_routing, total_alterations, total_heuristic_link, total_work

    def read_rounds (self) -> np.ndarray:
        total_rounds = np.empty(self.num_sims)
        
        for sim_id in range(1, self.num_sims + 1):
            with open(self.file_path / f"{sim_id}/simulation_info.txt", 'r') as file:
                for line in file:
                    if line.startswith("num-rounds,"):
                        # Split the line by comma and get the second part
                        num_rounds = line.split(",")[1]
                        #print(int(num_rounds))
                        total_rounds[sim_id - 1] = int(num_rounds)
                        break

        #print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return total_rounds
        
    def read_exec_time (self) -> np.ndarray:
        exec_time = np.empty(self.num_sims)
        
        tempo_regex = re.compile(r'command took .*?(\d+):(\d+):(\d+\.\d+)')

        for sim_id in range(1, self.num_sims + 1):
            with open(self.file_path / f"{sim_id}/sim.txt", 'r') as file:
                linhas = file.readlines()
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
                        exec_time[sim_id - 1] = int(tempo_ms)

        #print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return exec_time

    def read_throughput (self) -> np.ndarray:
        raw = np.zeros((self.num_sims, self.max_rounds), dtype=np.ndarray)

        for sim_id in range(1, self.num_sims + 1):
            file_df = pd.read_csv(self.file_path / f"{sim_id}/throughput.csv")

            for _, row in file_df.iterrows():
                raw[row["round"]] += row["completed_requests"]
                raw[row["round"]] += row["completed_requests"]

        raw = np.array([ np.pad(line, (0, self.max_rounds - len(line))) for line in raw ])
        completed_requests = np.sum(raw, axis=0) / self.num_sims

        print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return completed_requests

    def read_active_ports (self, sims: int = None) -> None:
        sims = list(range(1, self.num_sims + 1)) if sims is None else [ sims ]
        active_ports = np.zeros((self.num_switches, self.max_rounds))

        for sim_id in sims:
            file_df = pd.read_csv(self.file_path / f"{sim_id}/switches_active_ports_per_round.csv")

            for _, row in file_df.iterrows():
                active_ports[row["switch"], row["round"]] += row["active_ports"]
                active_ports[row["switch"] + 1, row["round"]] += row["active_ports"]

        for switch in active_ports:
            for i in range(1, self.max_rounds):
                switch[i] += switch[i - 1]

        print(f"finish reading {self.num_nodes}|{self.switch_size}")
        return active_ports / len(sims)
