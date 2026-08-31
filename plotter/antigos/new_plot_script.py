import os
import sys

import scienceplots


#scienceplots

import matplotlib as mpl
import matplotlib.pyplot as plt
import numpy as np

from importlib import reload

import DataReader as DataReader
import Plotter as Plotter

reload(DataReader)
reload(Plotter)

plt.style.use(["science","ieee"])
plt.rcParams.update({"text.usetex": False,"font.family": "Times New Roman", "font.size": 14})  # Or another font

#mpl.rcParams.update(mpl.rcParamsDefault)
plt.rcParams.update({
    
})

projects = [ "cbOptNet",
#"cbOptNetHL",
"semiDisplayOpticNet",
"semiDisplayOpticNetHL",
#"semiDisplayOpticNetHLLRU",
#"semiDisplayOpticNetHLLFU",
"semiDisplayOpticNetHL2H",
#"semiDisplayOpticNetHL2HLFU",
#"semiDisplayOpticNetHL2HLRU",
#"semiDisplayOpticNetHLAP",
#,"SplayOpticNet"
]

num_datasets = 7
switch_sizes = [ [16,32,64,256],[32,92,162,734],[16,128,256,2048],[16,128,256,2048],[18,36,72,288],[16,32,64,256],[16,32,64,256] ]
small_switch_sizes = [16, 32, 128, 128, 18, 16, 16]
num_simulations = [ 30,1,1,1,1,1,30 ]
datasets = [ 
["bursty-0.4-1"], 
["facebookDS"], 
["hpcDS-exact_boxlib_cns_nospec_large"], 
["normalDS-0.2"],
["pfabDS-trace_0_5"],
["skewed-1-0.4"],
["tor"] 
]
num_nodes = [ [128],[367],[1024],[1024],[144],[128],[128]]
mus = [ [1],[1],[1],[1],[1],[1],[1] ]
num_msg = [10000, 1000000, 1000000, 10000, 1000000, 10000, 10000]
output_folder = [ 
"bursty-0.4-1", 
"facebookDS", 
"hpcDS-exact_boxlib_cns_nospec_large", 
"normalDS",
"pfabDS-trace",
"skewed-1-0.4",
"tor"
]

rounds_ylim = [3,3.5,4,3,3,3,2.5]
rounds_normalize = [4,6,6,4,6,4,4]
rounds_normalize_1e = [1e4,1e6,1e6,1e4,1e6,1e4,1e4]
total_work_ylim = [3.5,7.5,5,4.5,4.5,3.5,2]
total_work_normalize = [5,7,7,5,7,5,5]
total_work_normalize_1e = [1e5,1e7,1e7,1e5,1e7,1e5,1e5]

mirrored = [ "mirrored" ]


for i in range(num_datasets):
    if not os.path.exists(f"output/{output_folder[i]}"):
        os.makedirs(f"output/{output_folder[i]}")

    tor_data = []

    for project in projects:
        for dataset in datasets[i]:
            for num_node in num_nodes[i]:
                for switch_size in switch_sizes[i]:
                    for mu in mus[i]:
                        tor_data.append(
                            DataReader.DataReader(
                                dataset, project, num_node, switch_size, num_simulations[i], mu
                            )
                        )

    tor_data: np.ndarray[DataReader] = np.array(tor_data)

    slc = [ i for i in range(len(tor_data)) ]

    print(tor_data[slc])
    
    # Collect unique values of data.switch_size
    unique_switch_sizes = set(data.switch_size for data in tor_data[slc])

    # Define a list of unique colors
    colors_switch_size = ['r', 'g', 'b', 'k']#plt.cm.tab10.colors[:len(unique_switch_sizes)]  # Using a predefined colormap for colors

    # Create a dictionary mapping each unique switch_size to a unique color
    color_dict_switch_size = dict(zip(unique_switch_sizes, colors_switch_size))

    color_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNetHL2H": "black",
        "semiDisplayOpticNetHL2HLFU": "red",
        "semiDisplayOpticNetHL2HLRU": "blue",
        "cbOptNet": "green",
        "semiDisplayOpticNet": "red",
        "semiDisplayOpticNetHL": "blue",
    }
    linestyles = ['-', '--', ':', '-.']
    linestyles_dict_switch_size = dict(zip(unique_switch_sizes, linestyles))
    
    linestyle_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNetHL2H": "-",
        "semiDisplayOpticNetHL2HLFU": "--",
        "semiDisplayOpticNetHL2HLRU": ":",
        "cbOptNet": "-.",
        "semiDisplayOpticNet": "--",
        "semiDisplayOpticNetHL": ":",
    }
 
    
    # Collect unique values of data.switch_size
    unique_projects = set(data.project for data in tor_data[slc])

    # Define a list of unique colors
    #colors = plt.cm.tab10.colors[:len(unique_projects)]  # Using a predefined colormap for colors

    # Create a dictionary mapping each unique switch_size to a unique color
    #color_dict_project = dict(zip(unique_projects, colors_project))
    color_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNetHL2H": "black",
        "semiDisplayOpticNetHL2HLFU": "red",
        "semiDisplayOpticNetHL2HLRU": "blue",
        "cbOptNet": "green",
        "semiDisplayOpticNet": "red",
        "semiDisplayOpticNetHL": "blue",
    }
    linestyle_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNetHL2H": "-",
        "semiDisplayOpticNetHL2HLFU": "--",
        "semiDisplayOpticNetHL2HLRU": ":",
        "cbOptNet": "-.",
        "semiDisplayOpticNet": "--",
        "semiDisplayOpticNetHL": ":",
    }
    colors = ['red', 'green', 'blue', 'black'] 
    linestyles = ["-", "--", ":", "-."]  # Contínua, tracejada, pontilhada, ponto-traço

    
    ##############################PER PROJECT############################################
    
    fig, ax = plt.subplots(figsize=(7, 4))
    ax.set_xlabel(datasets[i][0])
        
    ax.set_ylabel(f"Work $10^{total_work_normalize[i]}$")
    ax.set_ylim(0, total_work_ylim[i])  # Setting y-axis limit
    Plotter.Plotter.total_work_link_updates(tor_data[slc], normalize=total_work_normalize_1e[i], ax=ax)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/total_work.png", dpi=300, transparent=False)
    plt.close(fig)

    print("finish")
    '''
    '''
    fig, ax = plt.subplots(figsize=(7, 4))
    ax.set_xlabel(datasets[i][0])
    
    ax.set_ylabel(f"Rounds $10^{rounds_normalize[i]}$")
    ax.set_ylim(0, rounds_ylim[i])  # Setting y-axis limit
    Plotter.Plotter.total_rounds( tor_data[slc], normalize=rounds_normalize_1e[i], ax=ax)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/rounds.png", dpi=300, transparent=False)
    plt.close(fig)
    '''
    '''
    data_filtered =  [x for x in tor_data[slc] if x.project in ("cbOptNet","semiDisplayOpticNet","semiDisplayOpticNetHL","semiDisplayOpticNetHL2H")] # tor_data[slc]
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")
    
    data_filtered_small_p = [x for x in tor_data[slc] if x.switch_size == small_switch_sizes[i]]

    for data in data_filtered_small_p:
        color = color_dict_project[data.project]  
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}"
        for data in data_filtered_small_p
    ], loc="best", frameon=False)

    #ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches_per_project.png", dpi=300, transparent=False)
    #plt.show()
    plt.close(fig)

    print("finish")
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active ports per switch (n="+str(num_nodes[i][0])+",p="+str(int(small_switch_sizes[i]/2))+")")
    ax.set_xlabel("% ports")
    ax.set_ylabel("% switches")

    for data in data_filtered_small_p:
        color = color_dict_project[data.project]   
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}"
        for data in data_filtered_small_p
    ], loc="best", frameon=False)

    #ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports_per_project.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
    ax.set_xlabel("routing")
    ax.set_ylabel("% switches")
    
    for data in data_filtered_small_p:
        color = color_dict_project[data.project]   
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}"
        for data in data_filtered_small_p
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings_per_project.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")

    # In[ ]:
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
    ax.set_xlabel("link updates")
    ax.set_ylabel("% switches")
    
    for data in data_filtered_small_p:
        color = color_dict_project[data.project]   
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}"
        for data in data_filtered_small_p
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations_per_project.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")
    '''
    '''
    ##############################CDFS############################################
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(tor_data[slc]):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in tor_data[slc]
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches.png", dpi=300, transparent=False)
    plt.close(fig)

    print("finish")

    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active ports per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% ports")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(tor_data[slc]):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([ 
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in tor_data[slc]
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("routing")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(tor_data[slc]):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in tor_data[slc]
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")

    # In[ ]:
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("link updates")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(tor_data[slc]):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in tor_data[slc]
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations.png", dpi=300, transparent=False)
    plt.close(fig)
    print("finish")
    '''