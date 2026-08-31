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

plt.style.use(["science","ieee"])
plt.rcParams.update({"text.usetex": False,"font.family": "Times New Roman", "font.size": 14})  # Or another font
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
#switch_sizes = [ [16,64,256],[32,162,734],[16,256,2048],[16,256,2048],[18,72,288],[16,64,256],[16,64,256] ]
std_switch_sizes = [ [16,32,64,256],[46,92,184,734],[128,256,512,2048],[16,128,256,2048],[18,36,72,288],[16,32,64,256],[16,32,64,256] ]
small_switch_sizes = [16, 46, 128, 16, 18, 16, 16]
min_max_switches = [ [16,256],[46,734],[128,2048],[16,2048],[18,288],[16,256],[16,256] ]
switch_sizes = small_switch_sizes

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
"active_switches",
"switches_active_ports",
"switch_alterations",
"switch_routings"
]

# In[5]:
for i in [0,5,6]:# #1,2,4, #3,
    if not os.path.exists(f"output/{output_folder[i]}/final"):
        os.makedirs(f"output/{output_folder[i]}/final")

    tor_data = []

    for project in projects:
        for dataset in datasets[i]:
            for num_node in num_nodes[i]:
                #for switch_size in switch_sizes[i]:
                for mu in mus[i]:
                    tor_data.append(
                        DataReader.DataReader(
                            dataset, project, num_node, switch_sizes[i], num_simulations[i], mu
                        )
                    )

    tor_data = np.array(tor_data)

    # In[7]:

    slc = [ i for i in range(len(tor_data)) ]

    # In[8]:

    #print(tor_data[slc])

    # Collect unique values of data.switch_size
    unique_switch_sizes = sorted(set(data.switch_size for data in tor_data[slc]))

    # Define a list of unique colors
    colors_switch_size = ['r', 'g', 'b', 'k']#plt.cm.tab10.colors[:len(unique_switch_sizes)]  # Using a predefined colormap for colors

    # Create a dictionary mapping each unique switch_size to a unique color
    color_dict_switch_size = dict(zip(unique_switch_sizes, colors_switch_size))

    color_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNet": "red",
        "semiDisplayOpticNetHL": "blue",
        "semiDisplayOpticNetHL2H": "black",
        "semiDisplayOpticNetHL2HLFU": "red",
        "semiDisplayOpticNetHL2HLRU": "red",
        "cbOptNet": "blue",
        "cbOptNetHL": "blue",
        "cbOptNetHL2H": "black",
        "cbOptNetHL2HLRU": "blue",
        "SplayOpticNet": "green",
        "SplayOpticNetHL2HLRU": "green"
    }
    linestyles = ['-', '--', ':', '-.']
    linestyles_dict_switch_size = dict(zip(unique_switch_sizes, linestyles))
    
    linestyle_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNet": "--",
        "semiDisplayOpticNetHL": ":",
        "semiDisplayOpticNetHL2H": "-",
        "semiDisplayOpticNetHL2HLFU": "--",
        "semiDisplayOpticNetHL2HLRU": ":",
        "cbOptNet": "--",
        "cbOptNetHL": ":",
        "cbOptNetHL2H": "-",
        "cbOptNetHL2HLRU": ":",
        "SplayOpticNet": "--",
        "SplayOpticNetHL2HLRU": ":"
    }
    
    marker_dict_project: dict[str, str] = { #dict(zip(unique_projects, colors_project)) 
        "semiDisplayOpticNet": ".",
        "semiDisplayOpticNetHL2HLRU": "none",
        "cbOptNet": ".",
        "cbOptNetHL2HLRU": "none",
        "SplayOpticNet": ".",
        "SplayOpticNetHL2HLRU": "none" # "*"
    }
 
    # Collect unique values of data.switch_size
    unique_projects = set(data.project for data in tor_data[slc])

    # Define a list of unique colors
    colors_project = plt.cm.tab10.colors[:len(unique_projects)]  # Using a predefined colormap for colors

    # Create a dictionary mapping each unique switch_size to a unique color
    #color_dict_project = dict(zip(unique_projects, colors_project))
    colors = ['red', 'green', 'blue', 'black'] 
    linestyles = ["-", "--", ":", "-."]  # Contínua, tracejada, pontilhada, ponto-traço

    
    ##############################PER PROJECT DSN############################################
    data_filtered =  [x for x in tor_data[slc] if x.project in projects]

    if "active_switches" in plots:
    
        fig, ax = plt.subplots(figsize=(8, 4))
        ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
        ax.set_xlabel("% rounds")
        ax.set_ylabel("% switches")
        
        data_filtered_small_p = [x for x in data_filtered if x.switch_size == small_switch_sizes[i]]

        for data in data_filtered_small_p:
            color = color_dict_project[data.project]  
            linestyle = linestyle_dict_project[data.project]
            marker=marker_dict_project[data.project]
            Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle, marker=marker)

        ax.legend([
            f"{Plotter.Plotter.get_project_name(data)}"
            for data in data_filtered_small_p
        ], loc="best", frameon=False)

        #ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/active_switches.png", dpi=300, transparent=False)
        #plt.show()
        plt.close(fig)

        #print("finish")
    
    if "switches_active_ports" in plots:
    
        fig, ax = plt.subplots(figsize=(8, 4))
        ax.set_title("% active ports per switch (n="+str(num_nodes[i][0])+",p="+str(int(small_switch_sizes[i]/2))+")")
        ax.set_xlabel("% ports")
        ax.set_ylabel("% switches")

        for data in data_filtered_small_p:
            color = color_dict_project[data.project]   
            linestyle = linestyle_dict_project[data.project]
            marker=marker_dict_project[data.project]
            Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle, marker=marker)

        ax.legend([
            f"{Plotter.Plotter.get_project_name(data)}"
            for data in data_filtered_small_p
        ], loc="best", frameon=False)

        #ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/switches_active_ports.png", dpi=300, transparent=False)
        plt.close(fig)
        #print("finish")
    
    if "switch_routings" in plots:
        
        fig, ax = plt.subplots(figsize=(8, 4))
        ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
        ax.set_xlabel("routing")
        ax.set_ylabel("% switches")
        
        for data in data_filtered_small_p:
            color = color_dict_project[data.project]   
            linestyle = linestyle_dict_project[data.project]
            marker=marker_dict_project[data.project]
            Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle, marker=marker)

        ax.legend([
            f"{Plotter.Plotter.get_project_name(data)}"
            for data in data_filtered_small_p
        ], loc="best", frameon=False)

        ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/switch_routings.png", dpi=300, transparent=False)
        plt.close(fig)
        #print("finish")

    # In[ ]:
    
    
    if "switch_alterations" in plots:
    
        fig, ax = plt.subplots(figsize=(8, 4))
        ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
        ax.set_xlabel("link updates")
        ax.set_ylabel("% switches")
        
        for data in data_filtered_small_p:
            color = color_dict_project[data.project]   
            linestyle = linestyle_dict_project[data.project]
            marker=marker_dict_project[data.project]
            Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle, marker=marker)

        ax.legend([
            f"{Plotter.Plotter.get_project_name(data)}"
            for data in data_filtered_small_p
        ], loc="best", frameon=False)

        ax.plot()
        fig.savefig(f"output/{output_folder[i]}/final/switch_alterations.png", dpi=300, transparent=False)
        plt.close(fig)
        #print("finish")
    
    '''
    ##############################PER PROJECT CBN############################################
    data_filtered =  [x for x in tor_data[slc] if x.project in ("cbOptNet","cbOptNetHL","cbOptNetHL2H")] # tor_data[slc]
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0]) + ",p=" + str(int(small_switch_sizes[i] / 2)) + ")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")
    
    data_filtered_small_p = [x for x in data_filtered if x.switch_size == small_switch_sizes[i]]

    for data in data_filtered_small_p:
        color = color_dict_project[data.project]  
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}"
        for data in data_filtered_small_p
    ], loc="best", frameon=False)

    #ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches_per_project_cbn.png", dpi=300, transparent=False)
    #plt.show()
    plt.close(fig)

    #print("finish")
    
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
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports_per_project_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    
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
    fig.savefig(f"output/{output_folder[i]}/switch_routings_per_project_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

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
    fig.savefig(f"output/{output_folder[i]}/switch_alterations_per_project_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    ''' 
    ''' 
    ##############################################################################
    data_filtered =  [x for x in tor_data[slc] if x.project =="semiDisplayOpticNetHL2H"] # tor_data[slc]
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Active switches per round")
    ax.set_xlabel("Rounds $10^3$")
    ax.set_ylabel("Switches Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyle_dict_project[data.project]
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches_2h.png", dpi=300, transparent=False)
    plt.close(fig)

    #print("finish")
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF \% of active ports for switches")
    ax.set_xlabel("Ports Percentage")
    ax.set_ylabel("Switch Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[11]:

    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Active Ports per Round")
    ax.set_xlabel("Rounds")
    ax.set_ylabel("Ports Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_active_ports(data.cdf_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_ports_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:


    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Routings per Node")
    ax.set_xlabel("Routing $10^3$")
    ax.set_ylabel("Node Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_routings(data.cdf_node_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/node_routings_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:

    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Link Updates per Node")
    ax.set_xlabel("Link Updates")
    ax.set_ylabel("Node Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_alterations(data.cdf_node_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/node_alterations_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    # In[ ]:


    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Routings per Switch")
    ax.set_xlabel("Routing")
    ax.set_ylabel("Switches Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:

    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("CDF Link Updates per Switch")
    ax.set_xlabel("Link Updates")
    ax.set_ylabel("Switches Percentage")

    for data in data_filtered:
        color = color_dict_switch_size[data.switch_size]  # Get color based on switch_size
        linestyle = linestyles_dict_switch_size[data.switch_size]
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--{data.dataset}--n={data.num_nodes}--p={int(data.switch_size/2)}--$|SW|$={data.num_switches}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations_2h.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    '''
    '''
    ##############################CDFS############################################
    data_filtered =  [x for x in tor_data[slc] if x.project =="semiDisplayOpticNetHL2H"] # tor_data[slc]
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches.png", dpi=300, transparent=False)
    plt.close(fig)

    #print("finish")
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active ports per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% ports")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([ 
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("routing")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("link updates")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    '''
    '''
    ##############################CDFS DSN 2H############################################
    data_filtered =  [x for x in tor_data[slc] if x.project =="semiDisplayOpticNetHL2H"] # tor_data[slc]
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches_2h_dsn.png", dpi=300, transparent=False)
    plt.close(fig)

    #print("finish")

    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active ports per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% ports")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([ 
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports_2h_dsn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("routing")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings_2h_dsn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("link updates")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations_2h_dsn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    ##############################CDFS CBN 2H############################################
    data_filtered =  [x for x in tor_data[slc] if x.project =="cbOptNetHL2H"] # tor_data[slc]
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active rounds per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% rounds")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_active_switches(data.cdf_active_switches(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/active_switches_2h_cbn.png", dpi=300, transparent=False)
    plt.close(fig)

    #print("finish")

    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("% active ports per switch (n=" + str(num_nodes[i][0])+")")
    ax.set_xlabel("% ports")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_switches_active_ports(data.cdf_switch_active_ports(), ax, color=color, linestyle=linestyle)

    ax.legend([ 
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switches_active_ports_2h_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("routings per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("routing")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_routings(data.cdf_switch_routings(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_routings_2h_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")

    # In[ ]:
    
    
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.set_title("link updates per switch (n=" + str(num_nodes[i][0]) +")")
    ax.set_xlabel("link updates")
    ax.set_ylabel("% switches")

    for idx, data in enumerate(data_filtered):
        color = colors[idx % len(linestyles)]  # Alterna os estilos ciclicamente 
        linestyle = linestyles[idx % len(linestyles)]  # Alterna os estilos ciclicamente
        Plotter.Plotter.cdf_alterations(data.cdf_switch_alterations(), ax, color=color, linestyle=linestyle)

    ax.legend([
        f"{Plotter.Plotter.get_project_name(data)}--p={int(data.switch_size/2)}"
        for data in data_filtered
    ], loc="best", frameon=False)

    ax.plot()
    fig.savefig(f"output/{output_folder[i]}/switch_alterations_2h_cbn.png", dpi=300, transparent=False)
    plt.close(fig)
    #print("finish")
    '''