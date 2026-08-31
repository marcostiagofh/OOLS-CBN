import matplotlib.pyplot as plt
import dataclasses as dc
import numpy as np
from scipy import stats
import os 
import statsmodels.api as sm

print_ci = False

plt.style.use(["science","ieee"])
#plt.rcParams.update({"text.usetex": True, "font.family": "serif"})

abbr: dict[str, str] = {
    "cbOptNet": "CBN",
    "cbOptNetHL": "CBN",
    "cbOptNetHL2H": "CBN",
    "cbOptNetHL2HLRU": "CBN",
    "cbOptNetHL2HLRU": "CBN",
    "displayOpticNet": "ODSN",
    "semiDisplayOpticNet": "DSN",
    "semiDisplayOpticNetHL" : "DSN",
    "semiDisplayOpticNetHLAP": "DSN",
    "semiDisplayOpticNetHLLRU": "DSN",
    "semiDisplayOpticNetHLLFU": "DSN",
    "semiDisplayOpticNetHL2H": "DSN",
    "semiDisplayOpticNetHL2HLFU": "DSN",
    "semiDisplayOpticNetHL2HLRU": "DSN",
    "SplayOpticNet": "SN",
    "SplayOpticNetHL2H": "SN",
    "SplayOpticNetHL2HLFU": "SN",
    "SplayOpticNetHL2HLRU": "SN",
}

@dc.dataclass()
class Plotter:
    
    @classmethod
    def calculate_stats(cls, file, dataset, nodes, switch_size, baseline, arr, confidence_level=0.95, print_ci=False, metric=""):
        # Calculate statistics
        n = len(arr)
        mean = np.mean(arr)
        std = np.std(arr, ddof=1)
        

        # Calculate confidence interval            
        lower, upper = stats.t.interval(
            confidence_level,
            df=n - 1,
            loc=mean,
            scale=std / np.sqrt(n)
        )

        # Como o intervalo t é simétrico, basta armazenar a margem
        ci_margin = upper - mean

        if print_ci:
            print("metric:", metric)
            print("dataset:", dataset)
            print("nodes:", nodes)
            print("switch size:", switch_size/2)                
            print("no. of sim.:", n)
            print("baseline:", baseline)                
            print("mean:", mean)
            print("std:", std)
            print("lower:", lower)
            print("upper:", upper)
            print("ci_margin:", ci_margin)
            
            file.write("{},{},{},{},{},{},{}\n".format(dataset, nodes, switch_size/2, baseline, mean, lower, upper))
            
        return mean, std, ci_margin
    
    @classmethod
    def get_baseline_name (cls, hl_project) -> str:       
        
        if hl_project == "OOLS(DSN)":
            return "semiDisplayOpticNet"
        elif hl_project == "OOLS(CBN)":
            return "cbOptNet"
        elif hl_project == "OOLS(SN)":
            return "SplayOpticNet"
        else:
            return ""
            
    @classmethod
    def get_project_name (cls, data) -> str:
        project = abbr[data.project]
        
        '''
        if data.project == "semiDisplayOpticNetHL":
            return "OOLS-1H(DSN)"
        elif data.project == "semiDisplayOpticNetHLLFU":
            return "OOLS-1H(DSN,LFU)"
        elif data.project == "semiDisplayOpticNetHLLRU":
            return "OOLS-1H(DSN,LRU)"
        elif data.project == "semiDisplayOpticNetHL2H":
            return "OOLS-2H(DSN)"
        elif data.project == "semiDisplayOpticNetHL2HLFU":
            return "OOLS-2H(DSN,LFU)"
        elif data.project == "semiDisplayOpticNetHL2HLRU":
            return "OOLS-2H(DSN,LRU)"
        elif data.project == "semiDisplayOpticNetHLAP":
            return "OOLS-1H(DSN,AP)"
        elif data.project == "cbOptNetHL":
            return "OOLS-1H(CBN)"
        elif data.project == "cbOptNetHL2H":
            return "OOLS-2H(CBN)"
        elif data.project == "cbOptNetHL2HLFU":
            return "OOLS-2H(CBN,LFU)"
        elif data.project == "cbOptNetHL2HLRU":
            return "OOLS-2H(CBN,LRU)"
        else:
            return f"{project}"
        '''
        if "semiDisplayOpticNetHL" in data.project:
            return "OOLS(DSN)"
        elif "cbOptNetHL" in data.project:
            return "OOLS(CBN)"
        elif "SplayOpticNetHL" in data.project:
            return "OOLS(SN)"
        else:
            return f"{project}"
  
    @classmethod
    def exec_time (
        cls, plot_data: list, normalize: int = 1, ax: plt.axes = None
    ) -> None:
        project_names = []
        switch_sizes = []
        exec_time_avg = []
        exec_time_std = []
        exec_time_ci = []
        
        output_file = f"./output/exec_time_reduction.csv"
        if os.path.exists(output_file):
            file = open(output_file, "a")
        else:
            file = open(output_file, "w")
            file.write("dataset, nodes, switch_size, baseline, mean, lower, upper\n")
    
        for data in plot_data:
            project_name = cls.get_project_name(data)
            switch_sizes.append(data.switch_size)
            exec_time = data.read_exec_time()   
            project_names.append(project_name)
            
            mean, std, ci_margin = cls.calculate_stats(file, data.dataset, data.num_nodes, data.switch_size, data.project, exec_time, confidence_level=0.95, print_ci=False)
                
            exec_time_avg.append(mean / normalize)
            exec_time_std.append(std / normalize)
            exec_time_ci.append(ci_margin / normalize) 

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("Total Work")
            ax.set_xlabel("Project")
            ax.set_ylabel("Exec. time * 10 ^ 4 (in sec.)")

        file.close()
        
        bar_width = 0.5
        project_indices = range(len(project_names))
   
        for i in range(len(project_names)):
            ax.bar(
                project_indices[i], exec_time_avg[i],  
                width=bar_width, label="Exec. time" if i == 0 else "", color="grey"
            )    
            
            # Intervalo no topo da barra empilhada
            ax.errorbar(
                project_indices[i],
                exec_time_avg[i],
                yerr=exec_time_ci[i],
                fmt="none",
                ecolor="black",
                elinewidth=1.5,
                capsize=5,
                capthick=1.5,
                zorder=10
            )
            
        # Preserva os nomes sem modificar a lista
        original_project_names = project_names.copy()

        ax.legend(loc="best")

        # ------------------------------------------------------------
        # Primeiro nível: rótulo individual de cada barra
        # ------------------------------------------------------------

        project_indices = list(range(len(project_names)))

        ax.set_xticks(project_indices)
        ax.set_xticklabels([
            f"p={int(switch_size / 2)}"
            for switch_size in switch_sizes
        ])

        # ------------------------------------------------------------
        # Identifica os grupos consecutivos de projetos
        # ------------------------------------------------------------

        project_groups = []

        start = 0

        for i in range(1, len(original_project_names) + 1):

            group_finished = (
                i == len(original_project_names)
                or original_project_names[i] != original_project_names[start]
            )

            if group_finished:
                end = i - 1

                project_groups.append({
                    "name": original_project_names[start],
                    "start": start,
                    "end": end,
                    "center": (start + end) / 2
                })

                start = i

        # ------------------------------------------------------------
        # Segundo nível: nome centralizado do projeto
        # ------------------------------------------------------------

        tick_fontsize = ax.get_xticklabels()[0].get_fontsize()

        for group in project_groups:
            ax.text(
                group["center"],
                -0.075,
                group["name"],
                transform=ax.get_xaxis_transform(),
                ha="center",
                va="top",
                fontsize=tick_fontsize * 0.85,
                clip_on=False
            )

        # ------------------------------------------------------------
        # Divisórias entre projetos
        # ------------------------------------------------------------

        for group in project_groups[:-1]:
            boundary = group["end"] + 0.5

            # Parte dentro do gráfico
            ax.axvline(
                x=boundary,
                color="0.85",
                linewidth=0.8,
                linestyle="--",
                zorder=0
            )

            # Parte abaixo do eixo horizontal
            ax.plot(
                [boundary, boundary],
                [-0.13, 0],
                transform=ax.get_xaxis_transform(),
                color="0.60",
                linewidth=0.8,
                linestyle="-",
                clip_on=False,
                zorder=0
            )

        # Espaço entre os projetos e o nome do workload
        ax.xaxis.labelpad = 21

        # Reserva espaço inferior para:
        # 1. p=...
        # 2. nome do projeto
        # 3. nome do workload
        ax.figure.subplots_adjust(bottom=0.12)
  
    @classmethod
    def total_rounds (
        cls, plot_data: list, normalize: int = 1, ax: plt.axes = None
    ) -> None:
        project_names = []
        switch_sizes = []
        makespan_avg = []
        makespan_std = []
        makespan_ci = []
        reduction_dict = {}        

        output_file = f"./output/makespan_reduction.csv"
        if os.path.exists(output_file):
            file = open(output_file, "a")
        else:
            file = open(output_file, "w")        
            file.write("dataset, nodes, switch_size, baseline, mean, lower, upper\n")
    
        for data in plot_data:
            project_name = cls.get_project_name(data)
            switch_sizes.append(data.switch_size)
            rounds = data.read_rounds()   
            project_names.append(project_name)
            
            if "HL" in data.project:
                baseline_name = cls.get_baseline_name(project_name) 
                rounds_baseline = reduction_dict[baseline_name][data.switch_size]
                A = rounds_baseline
                B = rounds
                
                rounds_reduction_arr = [(A[i]-B[i])/A[i] for i in range(len(rounds))]
                
                _, _, _ = cls.calculate_stats(file, data.dataset, data.num_nodes, data.switch_size, baseline_name, rounds_reduction_arr, confidence_level=0.95, print_ci=True, metric="makespan reduction") 
            else:
                #initialize dict
                if data.project not in reduction_dict:
                    reduction_dict[data.project] = {}
                
                reduction_dict[data.project][data.switch_size] = rounds
            
            mean, std, ci_margin = cls.calculate_stats(file, data.dataset, data.num_nodes, data.switch_size, data.project, rounds, confidence_level=0.95, print_ci=False)
            
            makespan_avg.append(mean / normalize)
            makespan_std.append(std / normalize)
            makespan_ci.append(ci_margin / normalize) 

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("Total Work")
            ax.set_xlabel("Project")
            ax.set_ylabel("Work * 10 ^ 4")

        file.close()
        
        bar_width = 0.5
        project_indices = range(len(project_names))
   
        for i in range(len(project_names)):
            ax.bar(
                project_indices[i], makespan_avg[i],  
                width=bar_width, label="Makespan" if i == 0 else "", color="grey"
            )    
            
            # Intervalo no topo da barra empilhada
            ax.errorbar(
                project_indices[i],
                makespan_avg[i],
                yerr=makespan_ci[i],
                fmt="none",
                ecolor="black",
                elinewidth=1.5,
                capsize=5,
                capthick=1.5,
                zorder=10
            )
            
        # Preserva os nomes sem modificar a lista
        original_project_names = project_names.copy()

        ax.legend(loc="best")

        # ------------------------------------------------------------
        # Primeiro nível: rótulo individual de cada barra
        # ------------------------------------------------------------

        project_indices = list(range(len(project_names)))

        ax.set_xticks(project_indices)
        ax.set_xticklabels([
            f"p={int(switch_size / 2)}"
            for switch_size in switch_sizes
        ])

        # ------------------------------------------------------------
        # Identifica os grupos consecutivos de projetos
        # ------------------------------------------------------------

        project_groups = []

        start = 0

        for i in range(1, len(original_project_names) + 1):

            group_finished = (
                i == len(original_project_names)
                or original_project_names[i] != original_project_names[start]
            )

            if group_finished:
                end = i - 1

                project_groups.append({
                    "name": original_project_names[start],
                    "start": start,
                    "end": end,
                    "center": (start + end) / 2
                })

                start = i

        # ------------------------------------------------------------
        # Segundo nível: nome centralizado do projeto
        # ------------------------------------------------------------

        tick_fontsize = ax.get_xticklabels()[0].get_fontsize()

        for group in project_groups:
            ax.text(
                group["center"],
                -0.075,
                group["name"],
                transform=ax.get_xaxis_transform(),
                ha="center",
                va="top",
                fontsize=tick_fontsize * 0.85,
                clip_on=False
            )

        # ------------------------------------------------------------
        # Divisórias entre projetos
        # ------------------------------------------------------------

        for group in project_groups[:-1]:
            boundary = group["end"] + 0.5

            # Parte dentro do gráfico
            ax.axvline(
                x=boundary,
                color="0.85",
                linewidth=0.8,
                linestyle="--",
                zorder=0
            )

            # Parte abaixo do eixo horizontal
            ax.plot(
                [boundary, boundary],
                [-0.13, 0],
                transform=ax.get_xaxis_transform(),
                color="0.60",
                linewidth=0.8,
                linestyle="-",
                clip_on=False,
                zorder=0
            )

        # Espaço entre os projetos e o nome do workload
        ax.xaxis.labelpad = 21

        # Reserva espaço inferior para:
        # 1. p=...
        # 2. nome do projeto
        # 3. nome do workload
        ax.figure.subplots_adjust(bottom=0.12)
        
        '''
        bar_width = 0.5
        project_indices = range(len(project_names))
   
        for i in range(len(project_names)):
            ax.bar(
                project_indices[i], all_datasets_rounds[i],  
                width=bar_width, label="Makespan" if i == 0 else "", color="grey"
            )          
        
        
        distinct_switch_sizes = len(set(switch_sizes)) 
        half_position = int(distinct_switch_sizes/2) 
        i = 0
        while i < len(project_names):
            if (i-half_position) % distinct_switch_sizes != 0: 
                project_names[i] = ""
            i += 1
        ax.legend(loc="best")
        ax.set_xticks(project_indices)
        ax.set_xticklabels(["p="+str(int(x/2))+"\n"+y for x,y in zip(switch_sizes,project_names)])
        '''

    @classmethod
    def cbnet_link_updates (
        cls, plot_data: list, normalize: int = 1, ax: plt.axes = None
    ) -> None:
        project_names = []
        routing_means = []
        alteration_means = []
        heuristic_creation_means = []
        switch_sizes = []
        work_stds = []
        heuristic_link_creation = []        

        for data in plot_data:
            project_name = cls.get_project_name(data)
            
            avg_total_heuristic_link = 0
            if "HL" in data.project:
                total_routing, total_alterations, total_heuristic_link, total_work = data.read_operations_HL()
                avg_total_heuristic_link = total_heuristic_link.mean()/normalize           
            else:
                total_routing, total_alterations, total_work = data.read_operations()
                avg_total_heuristic_link = 0               
                
            project_names.append(project_name)
            routing_means.append(total_routing.mean() / normalize)
            alteration_means.append(total_alterations.mean() / normalize)
            work_stds.append((total_work / normalize).std())
            heuristic_link_creation.append(avg_total_heuristic_link)
            switch_sizes.append(data.switch_size)

        print(f"Mean: {mean}")
        print(f"std_dev: {std_dev}")
        print(f"95% Confidence Interval: {ci}")

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("Link Updates")
            ax.set_xlabel("Project")
            ax.set_ylabel("Work * 10 ^ 4")
            
        
        ax.bar(
            project_names, alteration_means, 
            bottom=heuristic_link_creation, label="Link Updates",  color=["grey"]
        )
        ax.bar(
            project_names, heuristic_link_creation, 
            label="Opportunistic Link Creation",  color=["red"]
        )
        ax.legend(loc="best")
        
    @classmethod
    def total_work_link_updates (
        cls, plot_data: list, normalize: int = 1, ax: plt.axes = None
    ) -> None:
        project_names = []
        routing_means = []
        alteration_means = []
        hl_creation_means = []
        switch_sizes = []
        total_work_avg = []
        total_work_std = [] 
        total_work_ci = [] 
        reduction_dict = {}
        
        output_file = f"./output/total_work_reduction.csv"
        if os.path.exists(output_file):
            file = open(output_file, "a")
        else:
            file = open(output_file, "w")
            file.write("dataset, nodes, switch_size, baseline, mean, lower, upper\n")
        
        for data in plot_data:
            project_name = cls.get_project_name(data)             
            #print(project_name)
            if "HL" in data.project:
                total_routing, total_alterations, total_hl_creation, total_work = data.read_operations_HL()
                
                baseline_name = cls.get_baseline_name(project_name) 
                total_work_baseline = reduction_dict[baseline_name][data.switch_size]
                A = total_work_baseline
                B = total_work
                
                total_work_reduction_arr = [(A[i]-B[i])/A[i] for i in range(len(total_work))]
                
                _, _, _ = cls.calculate_stats(file, data.dataset, data.num_nodes, data.switch_size, baseline_name, total_work_reduction_arr, confidence_level=0.95, print_ci=True, metric="total work reduction") 
            else:
                total_routing, total_alterations, total_work = data.read_operations()
                total_hl_creation = np.zeros(len(total_work))
                
                #initialize dict
                if data.project not in reduction_dict:
                    reduction_dict[data.project] = {}
                
                reduction_dict[data.project][data.switch_size] = total_work
            
            mean, std, ci_margin = cls.calculate_stats(file, data.dataset, data.num_nodes, data.switch_size, data.project, total_work, confidence_level=0.95, print_ci=False)            
                
            project_names.append(project_name)
            routing_means.append(total_routing.mean() / normalize)
            alteration_means.append(total_alterations.mean() / normalize)
            hl_creation_means.append(total_hl_creation.mean() / normalize)
            switch_sizes.append(data.switch_size)
            total_work_avg.append(mean/normalize)
            total_work_std.append(std/normalize)
            total_work_ci.append(ci_margin/normalize) 
            
            #print(project_names)
        file.close()         
       
        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("Total Work")
            ax.set_xlabel("Project")
            ax.set_ylabel("Work * 10 ^ 4")
            
        bar_width = 0.5
        project_indices = range(len(project_names))
   
        for i in range(len(project_names)):
            ax.bar(
                project_indices[i], alteration_means[i],
                bottom=hl_creation_means[i] + routing_means[i], 
                width=bar_width, label="Link Updates" if i == 0 else "", color="grey"
            )
            ax.bar(
                project_indices[i], hl_creation_means[i], 
                bottom=routing_means[i], 
                width=bar_width, label="Opportunistic Link Creation" if i == 0 else "", color="red"
            )
            ax.bar(
                project_indices[i], routing_means[i], 
                width=bar_width, label="Service Cost" if i == 0 else "", color="silver"
            )
            
            # Intervalo no topo da barra empilhada
            ax.errorbar(
                project_indices[i],
                total_work_avg[i],
                yerr=total_work_ci[i],
                fmt="none",
                ecolor="black",
                elinewidth=1.5,
                capsize=5,
                capthick=1.5,
                zorder=10
            )
            
        # Preserva os nomes sem modificar a lista
        original_project_names = project_names.copy()

        ax.legend(loc="best")

        # ------------------------------------------------------------
        # Primeiro nível: rótulo individual de cada barra
        # ------------------------------------------------------------

        project_indices = list(range(len(project_names)))

        ax.set_xticks(project_indices)
        ax.set_xticklabels([
            f"p={int(switch_size / 2)}"
            for switch_size in switch_sizes
        ])

        # ------------------------------------------------------------
        # Identifica os grupos consecutivos de projetos
        # ------------------------------------------------------------

        project_groups = []

        start = 0

        for i in range(1, len(original_project_names) + 1):

            group_finished = (
                i == len(original_project_names)
                or original_project_names[i] != original_project_names[start]
            )

            if group_finished:
                end = i - 1

                project_groups.append({
                    "name": original_project_names[start],
                    "start": start,
                    "end": end,
                    "center": (start + end) / 2
                })

                start = i

        # ------------------------------------------------------------
        # Segundo nível: nome centralizado do projeto
        # ------------------------------------------------------------

        tick_fontsize = ax.get_xticklabels()[0].get_fontsize()

        for group in project_groups:
            ax.text(
                group["center"],
                -0.075,
                group["name"],
                transform=ax.get_xaxis_transform(),
                ha="center",
                va="top",
                fontsize=tick_fontsize * 0.85,
                clip_on=False
            )

        # ------------------------------------------------------------
        # Divisórias entre projetos
        # ------------------------------------------------------------

        for group in project_groups[:-1]:
            boundary = group["end"] + 0.5

            # Parte dentro do gráfico
            ax.axvline(
                x=boundary,
                color="0.85",
                linewidth=0.8,
                linestyle="--",
                zorder=0
            )

            # Parte abaixo do eixo horizontal
            ax.plot(
                [boundary, boundary],
                [-0.13, 0],
                transform=ax.get_xaxis_transform(),
                color="0.60",
                linewidth=0.8,
                linestyle="-",
                clip_on=False,
                zorder=0
            )

        # Espaço entre os projetos e o nome do workload
        ax.xaxis.labelpad = 21

        # Reserva espaço inferior para:
        # 1. p=...
        # 2. nome do projeto
        # 3. nome do workload
        ax.figure.subplots_adjust(bottom=0.12)
            
    def cdf_active_switches (cdf_array: np.ndarray, ax: plt.axes = None, color: tuple = None, linestyle: str = "-", marker: str = ".") -> None:
        ecdf = sm.distributions.empirical_distribution.ECDF(cdf_array)

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("CDF Switches ativos por mais que (x) rounds")
            ax.set_xlabel("Rounds x 10^4")
            ax.set_ylabel("Porcentagem dos switches ativos")

        min_indx = max(min(cdf_array - 0.1), 0)
        x = np.linspace(min_indx, max(cdf_array))
        y = ecdf(x)

        # Plota a CDF
        if color is None:
            line = ax.step(100 * x, 100 * y, linestyle=linestyle, marker=marker)
        else:
            line = ax.step(100 * x, 100 * y, color=color, linestyle=linestyle, marker=marker)

        # 🔹 Limita o eixo X entre 0 e 14
        ax.set_xlim(0, 14)

        # 🔹 Garante que o eixo Y vá de 0% a 100%
        ax.set_ylim(0, 100)

        return line


    def cdf_active_ports (cdf_array: np.ndarray, ax: plt.axes = None, color: tuple = None, linestyle: str = "-", marker: str = ".") -> None:
        ecdf = sm.distributions.empirical_distribution.ECDF(cdf_array)

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("CDF Portas ativas por mais que (x) rounds")
            ax.set_xlabel("Rounds")
            ax.set_ylabel("Porcentagem de rounds por portas ativas")

        x = np.linspace(0, max(cdf_array) + 100)
        y = ecdf(x)

        if color is None:
            return ax.step(x, y, linestyle=linestyle, marker=marker)
        else:
            return ax.step(x, y, color=color, linestyle=linestyle, marker=marker)

    def cdf_switches_active_ports (cdf_array: np.ndarray, ax: plt.axes = None, color: tuple = None, linestyle: str = "-", marker: str = ".") -> None:
        ecdf = sm.distributions.empirical_distribution.ECDF(cdf_array)

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("CDF % portas ativas por Switch")
            ax.set_xlabel("Porcentagem de portas ativas")
            ax.set_ylabel("Porcentagem dos switches")

        min_indx = 0 #max(min(cdf_array - 0.1), 0)
        max_indx = max(cdf_array + 0.1)
        x = np.linspace(min_indx, max_indx)
        y = ecdf(x)
        
        if color is None:
            return ax.step(100*x, 100*y, linestyle=linestyle, marker=marker)
        else:
            return ax.step(100*x, 100*y, color=color, linestyle=linestyle, marker=marker)


    def cdf_routings (cdf_array: np.ndarray, ax: plt.axes = None, color: tuple = None, linestyle: str = "-", marker: str = ".") -> None:
        ecdf = sm.distributions.empirical_distribution.ECDF(cdf_array)

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("CDF roteamentos por objeto")
            ax.set_xlabel("Roteamentos x 10^3")
            ax.set_ylabel("Porcentagem dos objetos")

        min_indx = max(min(cdf_array - 10), 0)
        max_indx = max(cdf_array + 10)
        x = np.linspace(min_indx, max_indx)
        y = ecdf(x)

        if color is None:
            return ax.step(x, y, linestyle=linestyle, marker=marker)
        else:
            return ax.step(x, y, color=color, linestyle=linestyle, marker=marker)

    def cdf_alterations (cdf_array: np.ndarray, ax: plt.axes = None, color: tuple = None, linestyle: str = "-", marker: str = ".") -> None:
        ecdf = sm.distributions.empirical_distribution.ECDF(cdf_array)

        if ax is None:
            fig, ax = plt.subplots(figsize=(8, 4))
            ax.legend(loc="right")
            ax.set_title("CDF alterações por objeto")
            ax.set_xlabel("Alterações")
            ax.set_ylabel("Porcentagem dos objetos")

        min_indx = max(min(cdf_array - 2), 0)
        max_indx = max(cdf_array + 2)
        x = np.linspace(min_indx, max_indx)
        y = ecdf(x)

        if color is None:
            return ax.step(x, y, linestyle=linestyle, marker=marker)
        else:
            return ax.step(x, y, color=color, linestyle=linestyle, marker=marker)