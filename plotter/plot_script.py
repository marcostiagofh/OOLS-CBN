#!/usr/bin/env python
# coding: utf-8

# In[1]:
import os
import sys
import scienceplots
import matplotlib.pyplot as plt
import numpy as np

from importlib import reload

import DataReader as DataReader
import Plotter as Plotter


# In[2]:


reload(DataReader)
reload(Plotter)

plt.rcParams.update({
    "font.size": 12,        # tamanho geral da fonte
    "axes.titlesize": 16,   # título dos eixos
    "axes.labelsize": 14,   # rótulo dos eixos
    "xtick.labelsize": 10,  # rótulos do eixo X
    "ytick.labelsize": 10,  # rótulos do eixo Y
    "legend.fontsize": 12,  # fonte da legenda (se houver)
})

# In[3]:

projects = [ "cbOptNet",
"semiDisplayOpticNet",
"SplayOpticNet",
#"cbOptNetHL",
#"cbOptNetHL2H",
"cbOptNetHL2HLRU",
#"semiDisplayOpticNetHL",
#"semiDisplayOpticNetHLLFU",
#"semiDisplayOpticNetHLLRU",
#"semiDisplayOpticNetHL2H",
#"semiDisplayOpticNetHL2HLFU",
"semiDisplayOpticNetHL2HLRU",
#"semiDisplayOpticNetHLAP",
"SplayOpticNetHL2HLRU",
]

num_datasets = 7
#switch_sizes = [ [16,64,256],[46,184,734],[128,512,2048],[64,256,2048],[18,72,288],[16,64,256],[16,64,256] ]
std_switch_sizes = [ [16,32,64,256],[46,92,184,734],[128,256,512,2048],[16,128,256,2048],[18,36,72,288],[16,32,64,256],[16,32,64,256] ]
small_switch_sizes = [16, 46, 128, 16, 18, 16, 16]
min_max_switches = [ [16,256],[46,734],[128,2048],[16,2048],[18,288],[16,256],[16,256] ]
switch_sizes = min_max_switches

num_simulations = [ 30,1,1,1,1,30,30 ] #[30,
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

plots = [
"total_work",
#"rounds",
#"exec_time"
]

# In[5]:
for i in [0,5,6]:# #1,2,4, #3,
    if not os.path.exists(f"output/{output_folder[i]}/final"):
        os.makedirs(f"output/{output_folder[i]}/final")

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

    tor_data = np.array(tor_data)

    # In[7]:

    slc = [ i for i in range(len(tor_data)) ]

    # In[8]:

    print(tor_data[slc])

    # Collect unique values of data.switch_size
    unique_switch_sizes = sorted(set(data.switch_size for data in tor_data[slc]))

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
# In[9]:

    data_filtered =  [x for x in tor_data[slc] if x.project in projects]

    if "total_work" in plots:
        
        fig, ax = plt.subplots(figsize=(7, 4))
        ax.set_xlabel(datasets[i][0])
        
        if "facebook" in datasets[i][0] in datasets[i][0]:
            ax.set_ylabel("Work $10^7$")
            ax.set_ylim(0, 7.25)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e7, ax=ax)       
        elif "hpcDS" in datasets[i][0]:
            ax.set_ylabel("Work $10^7$")
            ax.set_ylim(0, 7.25)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e7, ax=ax)
        elif "pfabDS" in datasets[i][0]:
            ax.set_ylabel("Work $10^7$")
            ax.set_ylim(0, 7.25)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e7, ax=ax)        
        elif "normal" in datasets[i][0]:
            ax.set_ylabel("Work $10^5$")
            ax.set_ylim(0, 3.5)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e5, ax=ax)        
        elif "tor" in datasets[i][0]:
            ax.set_ylabel("Work $10^5$")
            ax.set_ylim(0, 3.5)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e5, ax=ax)        
        else:    
            ax.set_ylabel("Work $10^5$")
            ax.set_ylim(0, 3.5)  # Setting y-axis limit
            Plotter.Plotter.total_work_link_updates(data_filtered, normalize=1e5, ax=ax)
        
        ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/total_work.png", dpi=300, transparent=False)
        plt.close(fig)
    
    if "rounds" in plots:  
        
        fig, ax = plt.subplots(figsize=(7, 4))
        ax.set_xlabel(datasets[i][0])
        
        if "facebook" in datasets[i][0] or "hpcDS" in datasets[i][0] or "pfabDS" in datasets[i][0]:
            ax.set_ylabel("Rounds $10^6$")
            ax.set_ylim(0, 4)  # Setting y-axis limit
            Plotter.Plotter.total_rounds( data_filtered, normalize=1e6, ax=ax)      
        else:
            ax.set_ylabel("Rounds $10^4$")
            ax.set_ylim(0, 7)  # Setting y-axis limit
            Plotter.Plotter.total_rounds( data_filtered, normalize=1e4, ax=ax)

        ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/rounds.png", dpi=300, transparent=False)
        plt.close(fig)
    
    if "exec_time" in plots:  
        
        fig, ax = plt.subplots(figsize=(7, 4))
        ax.set_xlabel(datasets[i][0])
        
        if "facebook" in datasets[i][0] or "hpcDS" in datasets[i][0] or "pfabDS" in datasets[i][0]:
            ax.set_ylabel("Exec. time in ms. $10^6$")
            ax.set_ylim(0, 4)  # Setting y-axis limit
            Plotter.Plotter.exec_time( data_filtered, normalize=1e5, ax=ax )      
        else:
            ax.set_ylabel("Exec. time in ms. $10^4$")
            ax.set_ylim(0, 4)  # Setting y-axis limit
            Plotter.Plotter.exec_time( data_filtered, normalize=1e4, ax=ax )

        ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/exec_time.png", dpi=300, transparent=False)
        plt.close(fig)